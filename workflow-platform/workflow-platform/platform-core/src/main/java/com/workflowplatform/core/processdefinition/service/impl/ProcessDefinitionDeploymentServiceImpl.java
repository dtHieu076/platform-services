package com.workflowplatform.core.processdefinition.service.impl;

import com.workflowplatform.core.processdefinition.dto.request.DeployProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.ValidateBpmnRequest;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.dto.response.ValidateBpmnResponse;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessMessageEventReferenceEntity;
import com.workflowplatform.core.processdefinition.entity.enums.DeploySource;
import com.workflowplatform.core.processdefinition.entity.enums.MigrationPolicy;
import com.workflowplatform.core.processdefinition.integration.BpmnHashPort;
import com.workflowplatform.core.processdefinition.integration.BpmnParserPort;
import com.workflowplatform.core.processdefinition.integration.BpmnValidatorPort;
import com.workflowplatform.core.processdefinition.integration.MessageEventWebhookPort;
import com.workflowplatform.core.processdefinition.integration.ProcessDefinitionAuditPort;
import com.workflowplatform.core.processdefinition.integration.ProcessDefinitionDeploymentPort;
import com.workflowplatform.core.processdefinition.integration.ProcessTopicPort;
import com.workflowplatform.core.processdefinition.integration.ServiceTopicGrantPort;
import com.workflowplatform.core.processdefinition.mapper.ProcessDefinitionMapper;
import com.workflowplatform.core.processdefinition.policy.BpmnValidationPolicy;
import com.workflowplatform.core.processdefinition.policy.ProcessDeploymentPolicy;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessMessageEventReferenceRepository;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionDeploymentService;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProcessDefinitionDeploymentServiceImpl implements ProcessDefinitionDeploymentService {

  private static final String DEFAULT_RESOURCE_NAME = "process.bpmn";

  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionVersionRepository versionRepository;

  private final BpmnParserPort bpmnParser;
  private final BpmnValidatorPort bpmnValidator;
  private final BpmnHashPort bpmnHash;
  private final ProcessDefinitionDeploymentPort deploymentPort;
  private final ProcessTopicPort processTopicPort;
  private final ServiceTopicGrantPort serviceTopicGrantPort;
  private final ProcessDefinitionAuditPort audit;

  private final ProcessDeploymentPolicy deploymentPolicy;
  private final BpmnValidationPolicy validationPolicy;

  private final ClockPort clock;
  private final MessageEventWebhookPort messageEventWebhookPort;
  private final ProcessMessageEventReferenceRepository messageEventReferenceRepository;

  // ============================================================
  // 1. DEPLOY
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse deploy(
      UUID environmentId,
      String bpmnContent,
      String fileName,
      DeployProcessDefinitionRequest request,
      UUID actorId) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(bpmnContent, "bpmnContent");
    Objects.requireNonNull(request, "request");
    Objects.requireNonNull(actorId, "actorId");

    String effectiveFileName =
        fileName == null || fileName.isBlank() ? DEFAULT_RESOURCE_NAME : fileName.trim();

    // 1. Validate BPMN
    var validationResult = bpmnValidator.validate(bpmnContent);
    deploymentPolicy.validateParseResult(validationResult.valid(), validationResult.errors());

    // 2. Parse BPMN
    BpmnParserPort.ParsedBpmn parsedBpmn = bpmnParser.parse(bpmnContent);

    // 3. Topic assignments phải khớp chính xác
    deploymentPolicy.validateTopicAssignments(
        parsedBpmn.referencedTopics(), request.topicAssignments());

    deploymentPolicy.validateWebhookAssignments(
        parsedBpmn.messageEvents(), request.webhookAssignments());

    // 4. Load hoặc tạo mới Process Definition
    var now = clock.now();
    Optional<ProcessDefinitionEntity> existing =
        processDefinitionRepository.findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(
            environmentId, parsedBpmn.bpmnProcessId());

    ProcessDefinitionEntity processDefinition;
    int versionNumber;

    if (existing.isPresent()) {
      ProcessDefinitionEntity entity = existing.get();
      deploymentPolicy.validateCrossTeamConflict(entity.getOwnerTeamId(), request.ownerTeamId());

      entity.bumpVersion();
      versionNumber = entity.getLatestVersion();
      processDefinition = entity;
    } else {
      processDefinition =
          ProcessDefinitionEntity.createNew(
              environmentId,
              parsedBpmn.bpmnProcessId(),
              request.name(),
              null,
              request.ownerTeamId(),
              actorId,
              now);
      versionNumber = 1;
    }

    // 5. Deploy lên workflow engine
    var deploymentResult = deploymentPort.deploy(bpmnContent, effectiveFileName);

    // 6. Save definition
    processDefinition = processDefinitionRepository.save(processDefinition);

    // 7. Save version
    String contentHash = bpmnHash.sha256(bpmnContent);
    ProcessDefinitionVersionEntity version =
        ProcessDefinitionVersionEntity.createNew(
            processDefinition.getId(),
            versionNumber,
            deploymentResult.workflowDeploymentKey(),
            deploymentResult.workflowProcessDefinitionKey(),
            bpmnContent,
            contentHash,
            DeploySource.from(request.deploySource()),
            MigrationPolicy.from(request.migrationPolicy()),
            actorId,
            now,
            request.changeSummary());
    version = versionRepository.save(version);

    // 8. Sync topics (Process Definition Version → Service Task → Topic)
    List<ProcessTopicPort.ProcessTopicReference> topicReferences =
        processTopicPort.synchronize(
            environmentId,
            processDefinition.getId(),
            version.getId(),
            parsedBpmn.serviceTasks(),
            now);

    // 8.5. Sync message event → webhook references
    if (!parsedBpmn.messageEvents().isEmpty()) {
      syncMessageEventWebhookReferences(
          environmentId,
          processDefinition,
          version,
          parsedBpmn.messageEvents(),
          request.webhookAssignments());
    }

    Map<String, UUID> topicIdsByName =
        topicReferences.stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    ProcessTopicPort.ProcessTopicReference::topicName,
                    ProcessTopicPort.ProcessTopicReference::topicId,
                    this::requireSameTopicId));

    Map<String, DeployProcessDefinitionRequest.TopicServiceAssignment> assignmentsByTopic =
        request.topicAssignments().stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    DeployProcessDefinitionRequest.TopicServiceAssignment::topicName,
                    Function.identity()));

    // 9. Chuyển assignment → grant
    List<ServiceTopicGrantPort.ServiceTopicGrant> grants =
        parsedBpmn.referencedTopics().stream()
            .map(topicName -> createGrant(topicName, topicIdsByName, assignmentsByTopic))
            .toList();

    // 10. Grant additive permissions
    serviceTopicGrantPort.grantAll(environmentId, grants, actorId);

    // 11. Audit
    audit.deployed(actorId, processDefinition.getId(), versionNumber);

    // 12. Return detail
    return buildDeployDetail(processDefinition, version);
  }

  // ============================================================
  // 2. VALIDATE (dry-run)
  // ============================================================

  // ============================================================
  // 2. VALIDATE (dry-run)
  // ============================================================

  @Override
  public ValidateBpmnResponse validate(ValidateBpmnRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");
    Objects.requireNonNull(actorId, "actorId");

    // 1. Content non-empty
    validationPolicy.validateContentNotEmpty(request.bpmnContent());

    // 2. Validate syntax + structure
    ValidateBpmnResponse validationResult = bpmnValidator.validate(request.bpmnContent());

    // 3. Nếu invalid → audit + return luôn (đã có messageEvents từ validator nếu fail sau parse)
    if (!validationResult.valid()) {
      audit.validated(actorId, validationResult.bpmnProcessId(), false);
      return validationResult;
    }

    // 4. Parse metadata + service tasks + message events
    BpmnParserPort.ParsedBpmn parsedBpmn = bpmnParser.parse(request.bpmnContent());

    List<ValidateBpmnResponse.BpmnServiceTaskResponse> serviceTasks =
        parsedBpmn.serviceTasks().stream()
            .map(
                t ->
                    new ValidateBpmnResponse.BpmnServiceTaskResponse(
                        t.elementId(), t.elementName(), t.topicName()))
            .toList();

    List<ValidateBpmnResponse.BpmnMessageEventResponse> messageEvents =
        parsedBpmn.messageEvents().stream()
            .map(
                e ->
                    new ValidateBpmnResponse.BpmnMessageEventResponse(
                        e.elementId(),
                        e.elementName(),
                        e.messageName(),
                        e.correlationKeyExpr(),
                        e.elementType()))
            .toList();

    // 5. Build success response — processId từ parser (SSOT với deploy)
    ValidateBpmnResponse result =
        ValidateBpmnResponse.success(
            parsedBpmn.bpmnProcessId(),
            validationResult.warnings(),
            serviceTasks,
            messageEvents); // ← THÊM tham số thứ 4

    audit.validated(actorId, result.bpmnProcessId(), true);

    return result;
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private ServiceTopicGrantPort.ServiceTopicGrant createGrant(
      String topicName,
      Map<String, UUID> topicIdsByName,
      Map<String, DeployProcessDefinitionRequest.TopicServiceAssignment> assignmentsByTopic) {

    UUID topicId = topicIdsByName.get(topicName);
    if (topicId == null) {
      throw new IllegalStateException("Topic was not synchronized: " + topicName);
    }

    var assignment = assignmentsByTopic.get(topicName);
    if (assignment == null) {
      throw new IllegalStateException("Topic assignment was not found: " + topicName);
    }

    return new ServiceTopicGrantPort.ServiceTopicGrant(
        assignment.primaryServiceId(), topicId, topicName);
  }

  private UUID requireSameTopicId(UUID currentTopicId, UUID nextTopicId) {
    if (!currentTopicId.equals(nextTopicId)) {
      throw new IllegalStateException(
          "The same topicName was synchronized with different topic IDs");
    }
    return currentTopicId;
  }

  private ProcessDefinitionDetailResponse buildDeployDetail(
      ProcessDefinitionEntity definition, ProcessDefinitionVersionEntity version) {

    var versionSummary = ProcessDefinitionMapper.toVersionSummary(version, null);

    return ProcessDefinitionMapper.toDetail(
        definition,
        null, // ownerTeamName: code cũ truyền teamLookup.name — nhưng ở deploy path
        // không có để resolve (đã dùng TeamLookupPort trong CommandService).
        // Ở đây giữ null để khớp hành vi deploy cũ (List.of() tags).
        List.of(), // tags: deploy path không enrich tags
        List.of(versionSummary),
        ProcessDefinitionDetailResponse.ProcessInstanceStats.EMPTY);
  }

  private void syncMessageEventWebhookReferences(
      UUID environmentId,
      ProcessDefinitionEntity definition,
      ProcessDefinitionVersionEntity version,
      List<BpmnParserPort.ParsedMessageEvent> parsedEvents,
      List<DeployProcessDefinitionRequest.WebhookAssignment> assignments) {

    Map<String, BpmnParserPort.ParsedMessageEvent> parsedByElementId =
        parsedEvents.stream()
            .collect(
                Collectors.toMap(
                    BpmnParserPort.ParsedMessageEvent::elementId, Function.identity()));

    for (var assignment : assignments) {
      var parsed = parsedByElementId.get(assignment.elementId());
      if (parsed == null) {
        // validateWebhookAssignments đã bắt trường hợp này, nhưng defensive check
        throw new IllegalStateException(
            "Webhook assignment references unknown element: " + assignment.elementId());
      }

      messageEventWebhookPort.validateForMessageEvent(
          environmentId,
          assignment.webhookEndpointId(),
          assignment.messageName(),
          parsed.elementType());

      ProcessMessageEventReferenceEntity ref =
          ProcessMessageEventReferenceEntity.create(
              definition.getId(),
              version.getId(),
              assignment.webhookEndpointId(),
              parsed.elementId(),
              parsed.elementName(),
              parsed.messageName(),
              parsed.correlationKeyExpr());

      messageEventReferenceRepository.save(ref);
    }
  }
}
