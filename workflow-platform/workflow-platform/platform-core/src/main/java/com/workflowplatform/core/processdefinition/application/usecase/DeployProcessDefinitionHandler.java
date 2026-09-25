package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.command.TopicServiceAssignment;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionVersionViewMapper;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.DeployProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnHashPort;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnParserPort;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnValidatorPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionAuditPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionDeploymentPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionRepositoryPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionVersionRepositoryPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessTopicPort;
import com.workflowplatform.core.processdefinition.application.port.out.ServiceTopicGrantPort;
import com.workflowplatform.core.processdefinition.application.port.out.TeamLookupPort;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinitionVersion;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessDeploymentPolicy;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class DeployProcessDefinitionHandler implements DeployProcessDefinitionUseCase {

    private final ProcessDefinitionRepositoryPort processDefinitionRepositoryPort;
    private final ProcessDefinitionVersionRepositoryPort processDefinitionVersionRepositoryPort;
    private final BpmnParserPort bpmnParserPort;
    private final BpmnValidatorPort bpmnValidatorPort;
    private final BpmnHashPort bpmnHashPort;
    private final ProcessDefinitionDeploymentPort processDefinitionDeploymentPort;
    private final ProcessTopicPort processTopicPort;
    private final ServiceTopicGrantPort serviceTopicGrantPort;
    private final ProcessDefinitionAuditPort processDefinitionAuditPort;
    private final ProcessDeploymentPolicy processDeploymentPolicy;
    private final ProcessDefinitionViewMapper processDefinitionViewMapper;
    private final ProcessDefinitionVersionViewMapper processDefinitionVersionViewMapper;
    private final TeamLookupPort teamLookupPort;
    private final Clock clock;

    public DeployProcessDefinitionHandler(
            ProcessDefinitionRepositoryPort processDefinitionRepositoryPort,
            ProcessDefinitionVersionRepositoryPort processDefinitionVersionRepositoryPort,
            BpmnParserPort bpmnParserPort,
            BpmnValidatorPort bpmnValidatorPort,
            BpmnHashPort bpmnHashPort,
            ProcessDefinitionDeploymentPort processDefinitionDeploymentPort,
            ProcessTopicPort processTopicPort,
            ServiceTopicGrantPort serviceTopicGrantPort,
            ProcessDefinitionAuditPort processDefinitionAuditPort,
            ProcessDeploymentPolicy processDeploymentPolicy,
            ProcessDefinitionViewMapper processDefinitionViewMapper,
            ProcessDefinitionVersionViewMapper processDefinitionVersionViewMapper,
            TeamLookupPort teamLookupPort,
            Clock clock
    ) {
        this.processDefinitionRepositoryPort = Objects.requireNonNull(processDefinitionRepositoryPort, "processDefinitionRepositoryPort");
        this.processDefinitionVersionRepositoryPort = Objects.requireNonNull(processDefinitionVersionRepositoryPort, "processDefinitionVersionRepositoryPort");
        this.bpmnParserPort = Objects.requireNonNull(bpmnParserPort, "bpmnParserPort");
        this.bpmnValidatorPort = Objects.requireNonNull(bpmnValidatorPort, "bpmnValidatorPort");
        this.bpmnHashPort = Objects.requireNonNull(bpmnHashPort, "bpmnHashPort");
        this.processDefinitionDeploymentPort = Objects.requireNonNull(processDefinitionDeploymentPort, "processDefinitionDeploymentPort");
        this.processTopicPort = Objects.requireNonNull(processTopicPort, "processTopicPort");
        this.serviceTopicGrantPort = Objects.requireNonNull(serviceTopicGrantPort, "serviceTopicGrantPort");
        this.processDefinitionAuditPort = Objects.requireNonNull(processDefinitionAuditPort, "processDefinitionAuditPort");
        this.processDeploymentPolicy = Objects.requireNonNull(processDeploymentPolicy, "processDeploymentPolicy");
        this.processDefinitionViewMapper = Objects.requireNonNull(processDefinitionViewMapper, "processDefinitionViewMapper");
        this.processDefinitionVersionViewMapper = Objects.requireNonNull(processDefinitionVersionViewMapper, "processDefinitionVersionViewMapper");
        this.teamLookupPort = Objects.requireNonNull(teamLookupPort, "teamLookupPort");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public ProcessDefinitionDetailView execute(DeployProcessDefinitionCommand command) {
        Objects.requireNonNull(command, "deployProcessDefinitionCommand is required");

        /*
         * Bước 1:
         * Validate cấu trúc BPMN trước khi thay đổi dữ liệu.
         */
        var validationResult = bpmnValidatorPort.validate(command.bpmnContent());
        processDeploymentPolicy.validateParseResult(validationResult.valid(), validationResult.errors());

        /*
         * Bước 2:
         * Parse BPMN bằng nguồn dữ liệu chính thức.
         */
        BpmnParserPort.ParsedBpmn parsedBpmn = bpmnParserPort.parse(command.bpmnContent());

        /*
         * Bước 3:
         * Assignment phải khớp chính xác với tập Topic
         * được parse từ BPMN.
         */
        processDeploymentPolicy.validateTopicAssignments(parsedBpmn.referencedTopics(), command.topicAssignments());

        /*
         * Bước 4:
         * Kiểm tra trước Service được chọn.
         *
         * Lúc này chưa có topicId nên chưa gọi grant.
         * Việc kiểm tra Service hoàn chỉnh được thực hiện
         * bởi ServiceTopicGrantPort sau khi Topic đã được
         * synchronize.
         */
        Instant currentInstant = clock.instant();

        Optional<ProcessDefinition> existingProcessDefinition =
                processDefinitionRepositoryPort.findByEnvironmentAndBpmnProcessId(
                        command.environmentId(),
                        parsedBpmn.bpmnProcessId()
                );

        ProcessDefinition processDefinition;
        int versionNumber;

        if (existingProcessDefinition.isPresent()) {
            ProcessDefinition existing = existingProcessDefinition.get();
            UUID existingOwnerTeamId = existing.ownerTeamId() == null ? null : existing.ownerTeamId().value();

            processDeploymentPolicy.validateCrossTeamConflict(existingOwnerTeamId, command.ownerTeamId());

            processDefinition = existing.bumpVersion(currentInstant);
            versionNumber = processDefinition.latestVersion().value();
        } else {
            processDefinition = ProcessDefinition.createNew(
                    command.environmentId(),
                    parsedBpmn.bpmnProcessId(),
                    command.name(),
                    null,
                    command.ownerTeamId(),
                    command.actorId(),
                    currentInstant
            );
            versionNumber = 1;
        }

        /*
         * Bước 5:
         * Deploy BPMN lên workflow engine.
         */
        ProcessDefinitionDeploymentPort.DeploymentResult deploymentResult =
                processDefinitionDeploymentPort.deploy(command.bpmnContent(), command.fileName());

        /*
         * Bước 6:
         * Lưu Process Definition.
         */
        processDefinition = processDefinitionRepositoryPort.save(processDefinition);

        /*
         * Bước 7:
         * Lưu Process Definition Version.
         */
        String contentHash = bpmnHashPort.sha256(command.bpmnContent());

        ProcessDefinitionVersion processDefinitionVersion = ProcessDefinitionVersion.createNew(
                processDefinition.id().value(),
                versionNumber,
                deploymentResult.workflowDeploymentKey(),
                deploymentResult.workflowProcessDefinitionKey(),
                command.bpmnContent(),
                contentHash,
                command.deploySource(),
                command.migrationPolicy(),
                command.actorId(),
                currentInstant,
                command.changeSummary()
        );

        processDefinitionVersion = processDefinitionVersionRepositoryPort.save(processDefinitionVersion);

        /*
         * Bước 8:
         * Ensure Topic tồn tại và lưu:
         *
         * Process Definition Version
         *     → Service Task
         *         → Topic
         */
        List<ProcessTopicPort.ProcessTopicReference> topicReferences =
                processTopicPort.synchronize(
                        command.environmentId(),
                        processDefinition.id().value(),
                        processDefinitionVersion.id().value(),
                        parsedBpmn.serviceTasks(),
                        currentInstant
                );

        /*
         * Một Topic có thể được nhiều Service Task dùng.
         * Vì vậy merge function giữ cùng topicId khi
         * group theo topicName.
         */
        Map<String, UUID> topicIdsByName = topicReferences.stream().collect(
                Collectors.toUnmodifiableMap(
                        ProcessTopicPort.ProcessTopicReference::topicName,
                        ProcessTopicPort.ProcessTopicReference::topicId,
                        this::requireSameTopicId
                )
        );

        Map<String, TopicServiceAssignment> assignmentsByTopic = command.topicAssignments().stream().collect(
                Collectors.toUnmodifiableMap(TopicServiceAssignment::topicName, Function.identity())
        );

        /*
         * Bước 9:
         * Chuyển Topic assignment thành permission grant.
         */
        List<ServiceTopicGrantPort.ServiceTopicGrant> grants = parsedBpmn.referencedTopics().stream()
                .map(topicName -> createGrant(topicName, topicIdsByName, assignmentsByTopic))
                .toList();

        /*
         * Bước 10:
         * Cấp quyền additive.
         *
         * Adapter sẽ:
         * - Cho phép ACTIVE và INACTIVE.
         * - Từ chối SUSPENDED và DELETED.
         * - Không xóa permission cũ.
         * - Không tạo duplicate active permission.
         */
        serviceTopicGrantPort.grantAll(command.environmentId(), grants, command.actorId());

        /*
         * Bước 11:
         * Chỉ audit sau khi dữ liệu nội bộ đã hoàn tất.
         */
        processDefinitionAuditPort.deployed(command.actorId(), processDefinition.id().value(), versionNumber);

        String ownerTeamName = processDefinition.ownerTeamId() == null
                ? null
                : teamLookupPort.displayName(processDefinition.ownerTeamId().value());

        /*
         * Topic không phải Process Tag.
         */
        return processDefinitionViewMapper.toDetail(
                processDefinition,
                ownerTeamName,
                List.of(),
                List.of(processDefinitionVersionViewMapper.toView(processDefinitionVersion, null, false)),
                0,
                0
        );
    }

    private ServiceTopicGrantPort.ServiceTopicGrant createGrant(
            String topicName,
            Map<String, UUID> topicIdsByName,
            Map<String, TopicServiceAssignment> assignmentsByTopic
    ) {
        UUID topicId = topicIdsByName.get(topicName);
        if (topicId == null) {
            throw new IllegalStateException("Topic was not synchronized: " + topicName);
        }

        TopicServiceAssignment assignment = assignmentsByTopic.get(topicName);
        if (assignment == null) {
            throw new IllegalStateException("Topic assignment was not found: " + topicName);
        }

        return new ServiceTopicGrantPort.ServiceTopicGrant(assignment.primaryServiceId(), topicId, topicName);
    }

    private UUID requireSameTopicId(UUID currentTopicId, UUID nextTopicId) {
        if (!currentTopicId.equals(nextTopicId)) {
            throw new IllegalStateException("The same topicName was synchronized with different topic IDs");
        }
        return currentTopicId;
    }
}