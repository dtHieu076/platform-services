package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.common.scope.ScopedPrincipal;
import com.workflowplatform.core.infrastructure.bpmn.BpmnParserService;
import com.workflowplatform.core.infrastructure.bpmn.BpmnTargetElement;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.integration.ServiceEntity;
import com.workflowplatform.core.integration.ServiceRepository;
import com.workflowplatform.core.integration.ServiceTopicPermissionRepository;
import com.workflowplatform.core.integration.ServiceTopicPermissionRepositoryCustom;
import com.workflowplatform.core.job.JobEntity;
import com.workflowplatform.core.job.JobRepository;
import com.workflowplatform.core.processdefinition.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processinstance.dto.*;
import com.workflowplatform.core.topic.TopicEntity;
import com.workflowplatform.core.user.UserEntity;
import com.workflowplatform.core.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
import com.workflowplatform.core.incident.IncidentRepository;

import jakarta.annotation.PostConstruct;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import lombok.extern.slf4j.Slf4j;

/**
 * Service implementation for managing Zeebe process instances.
 */

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessInstanceServiceImpl implements ProcessInstanceService {

        private final ProcessInstanceRepository processInstanceRepository;
        private final ProcessInstanceElementRepository elementRepository;
        private final ProcessInstanceVariableRepository variableRepository;
        private final InstanceTokenMoveRepository tokenMoveRepository;
        private final ProcessDefinitionRepository processDefinitionRepository;
        private final ProcessDefinitionVersionRepository versionRepository;
        private final JobRepository jobRepository;
        private final ServiceRepository serviceRepository;
        private final ServiceTopicPermissionRepository serviceTopicPermissionRepository;
        private final UserRepository userRepository;
        private final ZeebeCommandService zeebeCommandService;
        private final ScopeGuard scopeGuard;
        private final AuthContextService authContextService;
        private final AuditLogWriter auditLogWriter;
        private final EntityManager entityManager;
        private final ObjectMapper objectMapper;
        // Added for bulk terminate (US-015 extended)
        private final BackgroundJobRepository backgroundJobRepository;
        private final IncidentRepository incidentRepository;
        private final PlatformTransactionManager transactionManager;
        private final BpmnParserService bpmnParserService;

        // Per-instance REQUIRES_NEW transaction so partial failures don't roll back
        // completed iterations
        private TransactionTemplate perInstanceTxTemplate;

        // Sync/async threshold and safety cap for bulk terminate
        private static final int BULK_SYNC_LIMIT = 100;
        private static final int BULK_MAX_MATCH = 10_000;

        private static final Map<String, List<BpmnTargetElementResponse>> TARGET_ELEMENTS_CACHE = new ConcurrentHashMap<>();
        private static final Map<String, Instant> TARGET_ELEMENTS_CACHE_EXPIRY = new ConcurrentHashMap<>();
        private static final Duration CACHE_TTL = Duration.ofMinutes(5);

        @PostConstruct
        void initTxTemplates() {
                this.perInstanceTxTemplate = new TransactionTemplate(transactionManager);
                this.perInstanceTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }

        @Override
        @Transactional
        public ProcessInstanceResponse start(String environment, StartProcessInstanceRequest request) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Resolve the target process definition entity
                ProcessDefinitionEntity processDefinition = processDefinitionRepository
                                .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId,
                                                request.getProcessKey())
                                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
                if ("suspended".equals(processDefinition.getStatus())) {
                        throw BusinessException.of(ErrorCode.PROCESS_SUSPENDED);
                }
                if ("archived".equals(processDefinition.getStatus())) {
                        throw BusinessException.of(ErrorCode.PROCESS_ARCHIVED);
                }

                // Step 2: Resolve the active ScopedPrincipal context (supports both users and
                // services)
                String callerType;
                UUID callerUserId = null;
                UUID callerServiceId = null;
                ScopedPrincipal principal = currentPrincipal();

                if (principal instanceof CurrentServicePrincipal) {
                        callerType = "service";
                        callerServiceId = principal.getId();
                        ServiceEntity service = serviceRepository.findById(callerServiceId)
                                        .filter(s -> "active".equals(s.getStatus()))
                                        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_AUTHORIZED));
                        boolean authorized = serviceTopicPermissionRepository
                                        .existsActivePermissionForProcess(service.getId(), processDefinition.getId());
                        if (!authorized) {
                                throw BusinessException.of(ErrorCode.SERVICE_NOT_AUTHORIZED);
                        }
                } else {
                        callerType = "user";
                        callerUserId = principal.getId();
                        scopeGuard.assertInScope(principal, processDefinition.getOwnerTeamId());
                }

                // Step 3: Fetch the latest process definition version
                ProcessDefinitionVersionEntity latestVersion = versionRepository
                                .findByProcessDefinitionIdAndVersionNumber(processDefinition.getId(),
                                                processDefinition.getLatestVersion())
                                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND,
                                                "No deployed version found"));

                // Step 4: Dispatch the CreateProcessInstance command to the Zeebe broker
                Map<String, Object> variables = new LinkedHashMap<>(
                                request.getVariables() == null ? Map.of() : request.getVariables());
                if (request.getBusinessKey() != null) {
                        variables.put("businessKey", request.getBusinessKey());
                }
                long zeebeProcessInstanceKey = zeebeCommandService.createProcessInstance(
                                latestVersion.getZeebeProcessDefinitionKey(), variables);

                // Step 5: Save the shadow instance record directly
                ProcessInstanceEntity instance = new ProcessInstanceEntity();
                instance.setEnvironmentId(environmentId);
                instance.setZeebeProcessInstanceKey(zeebeProcessInstanceKey);
                instance.setProcessDefinitionId(processDefinition.getId());
                instance.setProcessVersion(processDefinition.getLatestVersion());
                instance.setStatus("running");
                instance.setStartedByType(callerType);
                instance.setStartedByUserId(callerUserId);
                instance.setStartedByServiceId(callerServiceId);
                instance.setBusinessKey(request.getBusinessKey());
                instance.setInitialVariables(request.getVariables());
                instance.setStartTime(Instant.now());
                instance = processInstanceRepository.save(instance);

                // Step 6: Log the creation event to system audit logs
                writeAuditLog("instance.start", "process_instance", instance.getId().toString(), null,
                                Map.of("process_key", request.getProcessKey(), "started_by_type", callerType), null);

                // Step 7: Construct and return basic Response DTO
                return ProcessInstanceResponse.builder()
                                .instanceId(instance.getId())
                                .zeebeProcessInstanceKey(zeebeProcessInstanceKey)
                                .processKey(request.getProcessKey())
                                .processDefinitionId(processDefinition.getId())
                                .processVersion(processDefinition.getLatestVersion())
                                .businessKey(request.getBusinessKey())
                                .status("running")
                                .startedByType(callerType)
                                .startTime(instance.getStartTime() != null
                                                ? instance.getStartTime()
                                                : null)
                                .build();
        }

        @Override
        public PageResponse<ProcessInstanceListItemResponse> list(String environment, Integer page, Integer pageSize,
                        List<String> status, UUID processDefinitionId,
                        String processKey, String businessKey,
                        UUID startedByServiceId, Instant startedAfter,
                        Instant startedBefore, Boolean hasIncident,
                        String sortBy, String sortDir) {
                UUID environmentId = resolveEnvironmentId(environment);
                int pageIndex = Math.max(0, (page == null ? 1 : page) - 1);
                int size = pageSize == null ? 20 : Math.min(pageSize, 100);

                // Step 1: Resolve the team scope filters for the active principal
                Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentPrincipal());
                List<UUID> scopedProcessDefIds = scopeTeamIds == null ? null
                                : processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);

                // Step 2: Build dynamic specifications
                Specification<ProcessInstanceEntity> spec = (root, query, cb) -> {
                        List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
                        predicates.add(cb.equal(root.get("environmentId"), environmentId));
                        if (scopedProcessDefIds != null) {
                                predicates.add(root.get("processDefinitionId")
                                                .in(scopedProcessDefIds.isEmpty() ? List.of(UUID.randomUUID())
                                                                : scopedProcessDefIds));
                        }
                        if (status != null && !status.isEmpty()) {
                                predicates.add(root.get("status").in(status));
                        }
                        if (processDefinitionId != null) {
                                predicates.add(cb.equal(root.get("processDefinitionId"), processDefinitionId));
                        }
                        if (businessKey != null) {
                                predicates.add(cb.equal(root.get("businessKey"), businessKey));
                        }
                        if (startedByServiceId != null) {
                                predicates.add(cb.equal(root.get("startedByServiceId"), startedByServiceId));
                        }
                        if (startedAfter != null) {
                                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), startedAfter));
                        }
                        if (startedBefore != null) {
                                predicates.add(cb.lessThanOrEqualTo(root.get("startTime"), startedBefore));
                        }
                        return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
                };

                // Tìm đến dòng xử lý tham số sortField trong phương thức list() của
                // ProcessInstanceServiceImpl
                String sortField = (sortBy == null || sortBy.isBlank()) ? "startTime" : toCamelCase(sortBy);
                Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
                var pageResult = processInstanceRepository.findAll(spec,
                                PageRequest.of(pageIndex, size, Sort.by(direction, sortField)));

                // Step 3: Filter by processKey post-fetch if specified
                List<ProcessInstanceEntity> content = pageResult.getContent();
                if (processKey != null) {
                        content = content.stream().filter(pi -> {
                                ProcessDefinitionEntity pd = processDefinitionRepository
                                                .findById(pi.getProcessDefinitionId())
                                                .orElse(null);
                                return pd != null && processKey.equals(pd.getBpmnProcessId());
                        }).toList();
                }

                // Step 4: Filter by active incidents status
                if (Boolean.TRUE.equals(hasIncident)) {
                        content = content.stream().filter(
                                        pi -> !jobRepository.findByProcessInstanceIdAndStatusIn(pi.getId(),
                                                        List.of("pending")).isEmpty()
                                                        && countOpenIncidents(pi.getId()) > 0)
                                        .toList();
                }

                // Step 5: Map each item and compile list item responses
                List<ProcessInstanceListItemResponse> items = content.stream().map(this::toListItemResponse).toList();
                return PageResponse.of(items, pageIndex + 1, size, pageResult.getTotalElements());
        }

        @Override
        public ProcessInstanceDetailResponse getById(String environment, UUID id, Boolean includeVariables,
                        Boolean includeActiveElements) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Load targeted entity and verify permissions
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                ProcessDefinitionEntity processDefinition = processDefinitionRepository
                                .findById(instance.getProcessDefinitionId()).orElse(null);
                if (processDefinition != null) {
                        scopeGuard.assertInScope(currentPrincipal(), processDefinition.getOwnerTeamId());
                }

                // Step 2: Map plain fields to detailed response DTO converting timestamps to
                // Instant
                ProcessInstanceDetailResponse dto = new ProcessInstanceDetailResponse();
                dto.setId(instance.getId());
                dto.setZeebeProcessInstanceKey(instance.getZeebeProcessInstanceKey());
                dto.setProcessDefinitionId(instance.getProcessDefinitionId());
                dto.setProcessKey(processDefinition == null ? null : processDefinition.getBpmnProcessId());
                dto.setProcessName(processDefinition == null ? null : processDefinition.getName());
                dto.setProcessVersion(instance.getProcessVersion());
                dto.setBusinessKey(instance.getBusinessKey());
                dto.setStatus(instance.getStatus());
                dto.setStartedByType(instance.getStartedByType());
                dto.setStartTime(instance.getStartTime() != null ? instance.getStartTime()
                                : null);
                dto.setEndTime(instance.getEndTime() != null ? instance.getEndTime() : null);
                dto.setTerminateReason(instance.getTerminateReason());

                // Step 3: Populate active elements and locked jobs if requested
                if (!Boolean.FALSE.equals(includeActiveElements)) {
                        List<ProcessInstanceDetailResponse.ActiveElement> activeElements = elementRepository
                                        .findByProcessInstanceIdAndState(id, "active").stream()
                                        .map(e -> ProcessInstanceDetailResponse.ActiveElement.builder()
                                                        .elementInstanceKey(e.getElementInstanceKey())
                                                        .elementId(e.getElementId())
                                                        .elementName(e.getElementName() != null ? e.getElementName()
                                                                        : "")
                                                        .elementType(e.getElementType())
                                                        .enteredAt(e.getEnteredAt() != null
                                                                        ? e.getEnteredAt()
                                                                        : null)
                                                        .build())
                                        .toList();
                        dto.setActiveElements(activeElements);

                        List<ProcessInstanceDetailResponse.ActiveJobItem> activeJobs = jobRepository
                                        .findByProcessInstanceIdAndStatusIn(id, List.of("pending", "locked")).stream()
                                        .map(j -> ProcessInstanceDetailResponse.ActiveJobItem.builder()
                                                        .jobId(j.getId())
                                                        .zeebeJobKey(j.getZeebeJobKey())
                                                        .topicName(j.getTopicId() != null
                                                                        ? entityManager.find(TopicEntity.class,
                                                                                        j.getTopicId()).getName()
                                                                        : null)
                                                        .elementId(j.getActivityId())
                                                        .elementName(j.getActivityName() != null ? j.getActivityName()
                                                                        : "")
                                                        .status(j.getStatus())
                                                        .retryRemaining(j.getRetryRemaining())
                                                        .build())
                                        .toList();
                        dto.setActiveJobs(activeJobs);
                }

                // Step 4: Populate variable snapshots
                if (!Boolean.FALSE.equals(includeVariables)) {
                        List<ProcessInstanceDetailResponse.VariableItem> variables = variableRepository
                                        .findByProcessInstanceId(id)
                                        .stream()
                                        .map(v -> ProcessInstanceDetailResponse.VariableItem.builder()
                                                        .variableName(v.getVariableName())
                                                        .currentValue(v.getCurrentValue())
                                                        .scopeElementInstanceKey(v.getScopeElementInstanceKey())
                                                        .build())
                                        .toList();
                        dto.setVariables(variables);
                }

                // Step 5: Populate active incidents
                @SuppressWarnings("unchecked")
                List<Object[]> rawIncidents = (List<Object[]>) entityManager.createNativeQuery(
                                "SELECT id, incident_type, incident_message, created_at FROM incidents " +
                                                "WHERE process_instance_id = :id AND status = 'open'")
                                .setParameter("id", id).getResultList();
                List<ProcessInstanceDetailResponse.OpenIncidentItem> openIncidents = rawIncidents.stream()
                                .map(row -> ProcessInstanceDetailResponse.OpenIncidentItem.builder()
                                                .incidentId((UUID) row[0])
                                                .incidentType((String) row[1])
                                                .incidentMessage(row[2] != null ? (String) row[2] : "")
                                                .createdAt(row[3] != null
                                                                ? ((java.sql.Timestamp) row[3]).toInstant()

                                                                : null)
                                                .build())
                                .toList();
                dto.setOpenIncidents(openIncidents);

                return dto;
        }

        @Override
        @Transactional
        public ProcessInstanceResponse suspend(String environment, UUID id) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Load and verify definition is running
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                if (!"running".equals(instance.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING);
                }

                // Step 2: Apply soft suspend in database (bypasses Zeebe)
                instance.setStatus("suspended");
                processInstanceRepository.save(instance);

                // Step 3: Write event into audit logs
                writeAuditLog("instance.suspend", "process_instance", id.toString(), null, null, null);

                return toBasicResponse(instance);
        }

        @Override
        @Transactional
        public ProcessInstanceResponse resume(String environment, UUID id) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Load and verify definition is suspended
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                if (!"suspended".equals(instance.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING, "Instance is not suspended");
                }

                // Step 2: Apply active running status in database
                instance.setStatus("running");
                processInstanceRepository.save(instance);

                // Step 3: Write event into audit logs
                writeAuditLog("instance.resume", "process_instance", id.toString(), null, null, null);
                return toBasicResponse(instance);
        }

        @Override
        @Transactional
        public ProcessInstanceResponse terminate(String environment, UUID id, TerminateProcessInstanceRequest request) {
                UUID environmentId = resolveEnvironmentId(environment);
                UUID terminatedBy = currentPrincipal().getId();

                // Delegate to shared core so the exact same logic runs for single + bulk paths
                terminateInstanceCore(environmentId, id, request.getReason(), terminatedBy,
                                request.getNotifyActiveWorkers());

                // Reload to build response with the fresh terminated state
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                return toBasicResponse(instance);
        }

        @Override
        public ProcessInstanceHistoryResponse getHistory(String environment, UUID id) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Load process instance entity
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                ProcessDefinitionEntity processDefinition = processDefinitionRepository
                                .findById(instance.getProcessDefinitionId()).orElse(null);

                // Step 2: Build detailed history payload
                ProcessInstanceHistoryResponse dto = new ProcessInstanceHistoryResponse();
                dto.setInstanceId(instance.getId());
                dto.setProcessKey(processDefinition == null ? null : processDefinition.getBpmnProcessId());
                dto.setBusinessKey(instance.getBusinessKey());
                dto.setStartTime(instance.getStartTime() != null ? instance.getStartTime()
                                : null);
                dto.setEndTime(instance.getEndTime() != null ? instance.getEndTime() : null);
                dto.setStatus(instance.getStatus());

                // Step 3: Map element history list
                List<ProcessInstanceHistoryResponse.ElementHistoryItem> elementHistory = elementRepository
                                .findByProcessInstanceIdOrderByEnteredAtAsc(id).stream()
                                .map(e -> ProcessInstanceHistoryResponse.ElementHistoryItem.builder()
                                                .elementInstanceKey(e.getElementInstanceKey())
                                                .elementId(e.getElementId())
                                                .elementName(e.getElementName() != null ? e.getElementName() : "")
                                                .elementType(e.getElementType())
                                                .state(e.getState())
                                                .enteredAt(e.getEnteredAt() != null
                                                                ? e.getEnteredAt()
                                                                : null)
                                                .exitedAt(e.getExitedAt() != null
                                                                ? e.getExitedAt()
                                                                : null)
                                                .build())
                                .toList();
                dto.setElementHistory(elementHistory);

                // Step 4: Map variable updates from system audit trail
                @SuppressWarnings("unchecked")
                List<Object[]> rawVariableHistory = (List<Object[]>) entityManager.createNativeQuery(
                                "SELECT variable_name, before_state, after_state, reason, createdAt " +
                                                "FROM audit_logs WHERE resource_type='process_instance' AND resource_id=:id "
                                                +
                                                "AND action='instance.variable_update' ORDER BY createdAt ASC")
                                .setParameter("id", id.toString()).getResultList();
                List<ProcessInstanceHistoryResponse.VariableHistoryItem> variableHistory = rawVariableHistory.stream()
                                .map(row -> {
                                        Map<String, Object> before = row[1] != null
                                                        ? objectMapper.convertValue(row[1], Map.class)
                                                        : Map.of();
                                        Map<String, Object> after = row[2] != null
                                                        ? objectMapper.convertValue(row[2], Map.class)
                                                        : Map.of();
                                        UserEntity user = row[3] != null
                                                        ? entityManager.find(UserEntity.class, (UUID) row[3])
                                                        : null;
                                        return ProcessInstanceHistoryResponse.VariableHistoryItem.builder()
                                                        .variableName((String) row[0])
                                                        .oldValue(before.get("value"))
                                                        .newValue(after.get("value"))
                                                        .changeReason((String) row[3])
                                                        .changedBy(user != null ? user.getDisplayName() : "System")
                                                        .changedAt(
                                                                        row[4] != null ? ((java.sql.Timestamp) row[4])
                                                                                        .toInstant()

                                                                                        : null)
                                                        .build();
                                })
                                .toList();
                dto.setVariableHistory(variableHistory);

                // Step 5: Map resolved incident logs
                @SuppressWarnings("unchecked")
                List<Object[]> rawIncidentHistory = (List<Object[]>) entityManager.createNativeQuery(
                                "SELECT id, incident_type, incident_message, status, retry_attempts, resolved_at, resolution_note "
                                                +
                                                "FROM incidents WHERE process_instance_id = :id ORDER BY createdAt ASC")
                                .setParameter("id", id).getResultList();
                List<ProcessInstanceHistoryResponse.IncidentHistoryItem> incidentHistory = rawIncidentHistory.stream()
                                .map(row -> ProcessInstanceHistoryResponse.IncidentHistoryItem.builder()
                                                .incidentId((UUID) row[0])
                                                .incidentType((String) row[1])
                                                .incidentMessage(row[2] != null ? (String) row[2] : "")
                                                .status((String) row[3])
                                                .retryAttempts(((Number) row[4]).intValue())
                                                .resolvedAt(row[5] != null
                                                                ? ((java.sql.Timestamp) row[5]).toInstant()

                                                                : null)
                                                .resolutionNote((String) row[6])
                                                .build())
                                .toList();
                dto.setIncidentHistory(incidentHistory);

                // Step 6: Map administrator activities
                @SuppressWarnings("unchecked")
                List<Object[]> rawAdminActions = (List<Object[]>) entityManager.createNativeQuery(
                                "SELECT action, resource_name, actor_user_id, createdAt, reason FROM audit_logs " +
                                                "WHERE resource_type='process_instance' AND resource_id=:id " +
                                                "AND action != 'instance.variable_update' ORDER BY createdAt ASC")
                                .setParameter("id", id.toString()).getResultList();
                List<ProcessInstanceHistoryResponse.AdminActionItem> adminActions = rawAdminActions.stream()
                                .map(row -> {
                                        UserEntity user = row[2] != null
                                                        ? entityManager.find(UserEntity.class, (UUID) row[2])
                                                        : null;
                                        return ProcessInstanceHistoryResponse.AdminActionItem.builder()
                                                        .action((String) row[0])
                                                        .description((String) row[1])
                                                        .performedBy(user != null ? user.getDisplayName() : "System")
                                                        .performedAt(
                                                                        row[3] != null ? ((java.sql.Timestamp) row[3])
                                                                                        .toInstant()

                                                                                        : null)
                                                        .reason((String) row[4])
                                                        .build();
                                })
                                .toList();
                dto.setAdminActions(adminActions);

                return dto;
        }

        @Override
        @Transactional
        public Map<String, Object> updateVariable(String environment, UUID id, UpdateVariableRequest request) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Load and verify definition is active
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                if (!List.of("running", "suspended").contains(instance.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED);
                }

                // Step 2: Enforce mandatory two-step confirmation
                if (!Boolean.TRUE.equals(request.getConfirm())) {
                        throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED);
                }

                // Step 3: Map prior variables states
                long scopeKey = request.getScopeElementInstanceKey() == null
                                ? instance.getZeebeProcessInstanceKey()
                                : request.getScopeElementInstanceKey();
                Object oldValue = variableRepository
                                .findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(id,
                                                request.getVariableName(),
                                                scopeKey)
                                .map(ProcessInstanceVariableEntity::getCurrentValue)
                                .orElse(null);

                // Step 4: Dispatch the SetVariables command to Zeebe
                zeebeCommandService.setVariables(scopeKey, Map.of(request.getVariableName(), request.getNewValue()),
                                request.getScopeElementInstanceKey() != null);

                // Step 5: Write the modification event into audit logs
                writeAuditLog("instance.variable_update", "process_instance", id.toString(),
                                Map.of("value", oldValue == null ? Map.of() : oldValue),
                                Map.of("value", request.getNewValue(), "variableName", request.getVariableName()),
                                request.getReason());

                return Map.of("variable_name", request.getVariableName(), "old_value",
                                oldValue == null ? Map.of() : oldValue,
                                "new_value", request.getNewValue(), "changed_at", Instant.now().toString());
        }

        @Override
        @Transactional
        public Map<String, Object> moveToken(String environment, UUID id, MoveTokenRequest request) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: Load and verify targeted instance is active
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                if (!List.of("running", "suspended", "incident").contains(instance.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED);
                }

                // Step 2: Enforce two-step confirmation
                if (!Boolean.TRUE.equals(request.getConfirm())) {
                        throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED);
                }

                // Step 3: Validate element instance exits and is active
                ProcessInstanceElementEntity sourceElement = elementRepository
                                .findByProcessInstanceIdAndElementInstanceKeyAndState(id,
                                                request.getFromElementInstanceKey(), "active")
                                .orElseThrow(() -> BusinessException.of(ErrorCode.ELEMENT_INSTANCE_NOT_FOUND));

                // Step 4: Confirm targets are valid for the active BPMN version
                ProcessDefinitionVersionEntity version = versionRepository
                                .findByProcessDefinitionIdAndVersionNumber(instance.getProcessDefinitionId(),
                                                instance.getProcessVersion())
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));
                boolean targetExists = version.getBpmnContent().contains("id=\"" + request.getToElementId() + "\"");
                if (!targetExists) {
                        throw BusinessException.of(ErrorCode.INVALID_TARGET_ELEMENT);
                }

                // Step 5: Dispatch ModifyProcessInstanceCommand to Zeebe broker
                boolean cancelCurrent = request.getCancelCurrentToken() == null || request.getCancelCurrentToken();
                zeebeCommandService.modifyProcessInstance(instance.getZeebeProcessInstanceKey(),
                                request.getToElementId(),
                                cancelCurrent ? request.getFromElementInstanceKey() : null);

                // Step 6: Save move record tracking entity
                InstanceTokenMoveEntity move = new InstanceTokenMoveEntity();
                move.setProcessInstanceId(id);
                move.setFromElementInstanceKey(request.getFromElementInstanceKey());
                move.setFromElementId(request.getFromElementId());
                move.setFromElementName(sourceElement.getElementName());
                move.setToElementId(request.getToElementId());
                move.setMoveReason(request.getReason());
                move.setMovedBy(currentPrincipal().getId());
                move.setMovedAt(Instant.now());
                tokenMoveRepository.save(move);

                // Step 7: Log events into the system audit trail
                writeAuditLog("instance.token_move", "process_instance", id.toString(),
                                Map.of("from_element_id", request.getFromElementId()),
                                Map.of("to_element_id", request.getToElementId()), request.getReason());

                return Map.of("instance_id", id, "from_element_instance_key", request.getFromElementInstanceKey(),
                                "from_element_id", request.getFromElementId(), "to_element_id",
                                request.getToElementId(),
                                "moved_at", move.getMovedAt().toString());
        }

        @Override
        @Transactional(readOnly = true)
        public ProcessInstanceSummaryResponse getSummary(String environment, UUID id) {
                UUID environmentId = resolveEnvironmentId(environment);

                // 1. Load và kiểm tra tồn tại của thực thể quy trình
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));

                // 2. Kiểm tra phân quyền truy cập
                ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId())
                                .orElseThrow();
                scopeGuard.assertInScope(currentPrincipal(), pd.getOwnerTeamId());

                // 3. Thực thi đếm số lượng qua các tầng Repository tối ưu (Không sử dụng native
                // query thô tại đây)
                long activeElementsCount = elementRepository.countByProcessInstanceIdAndState(id, "active");
                long openIncidentsCount = incidentRepository.countByProcessInstanceIdAndStatus(id, "open");

                return ProcessInstanceSummaryResponse.builder()
                                .id(id)
                                .status(instance.getStatus())
                                .activeElementsCount((int) activeElementsCount)
                                .openIncidentsCount((int) openIncidentsCount)
                                .endTime(instance.getEndTime())
                                .build();
        }

        @Override
        @Transactional(readOnly = true)
        public String getBpmnXml(String environment, UUID id) {
                UUID environmentId = resolveEnvironmentId(environment);

                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));

                ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId())
                                .orElseThrow();
                scopeGuard.assertInScope(currentPrincipal(), pd.getOwnerTeamId());

                // Tìm phiên bản cấu trúc tương ứng
                ProcessDefinitionVersionEntity version = versionRepository
                                .findByProcessDefinitionIdAndVersionNumber(instance.getProcessDefinitionId(),
                                                instance.getProcessVersion())
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));

                String content = version.getBpmnContent();

                // Kiểm soát rủi ro bảo mật: ngăn chặn tệp tin quá khổ gây nghẽn máy chủ
                if (content != null && content.length() > 10 * 1024 * 1024) { // > 10MB
                        log.warn("Cảnh báo: Sơ đồ BPMN ID {} vượt quá 10MB ({})", pd.getId(), content.length());
                        throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Tệp sơ đồ quá lớn để hiển thị trực tiếp");
                }

                return content;
        }

        @Override
        @Transactional(readOnly = true)
        public List<BpmnTargetElementResponse> getMovableTargetElements(String environment, UUID id) {
                UUID environmentId = resolveEnvironmentId(environment);

                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));

                ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId())
                                .orElseThrow();
                scopeGuard.assertInScope(currentPrincipal(), pd.getOwnerTeamId());

                String cacheKey = instance.getProcessDefinitionId().toString() + ":" + instance.getProcessVersion();

                // 1. Kiểm tra dọn dẹp bộ nhớ đệm thủ công khi hết hạn sống (TTL Eviction)
                Instant expiry = TARGET_ELEMENTS_CACHE_EXPIRY.get(cacheKey);
                if (expiry != null && Instant.now().isAfter(expiry)) {
                        TARGET_ELEMENTS_CACHE.remove(cacheKey);
                        TARGET_ELEMENTS_CACHE_EXPIRY.remove(cacheKey);
                }

                // 2. Trả về ngay nếu có sẵn trong bộ nhớ đệm
                List<BpmnTargetElementResponse> cached = TARGET_ELEMENTS_CACHE.get(cacheKey);
                if (cached != null) {
                        return cached;
                }

                // 3. Phân tích cú pháp (BPMN Parsing) và chuyển đổi
                String bpmnXml = getBpmnXml(environment, id);
                List<BpmnTargetElement> parsedElements = bpmnParserService.parseTargetElements(bpmnXml);

                List<BpmnTargetElementResponse> results = parsedElements.stream()
                                .map(e -> new BpmnTargetElementResponse(e.getElementId(), e.getElementName(),
                                                e.getElementType()))
                                .toList();

                // 4. Lưu lại vào bộ đệm tĩnh của JVM
                TARGET_ELEMENTS_CACHE.put(cacheKey, results);
                TARGET_ELEMENTS_CACHE_EXPIRY.put(cacheKey, Instant.now().plus(CACHE_TTL));

                return results;
        }

        @Override
        @Transactional(readOnly = true)
        public BulkTerminatePreviewResponse previewBulkTerminate(String environment,
                        BulkTerminatePreviewRequest request) {
                UUID environmentId = resolveEnvironmentId(environment);
                ScopedPrincipal principal = currentPrincipal();
                Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(principal);
                List<UUID> scopedProcessDefIds = scopeTeamIds == null ? null
                                : processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);

                var f = request.getFilter() == null
                                ? new com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest.Filter()
                                : request.getFilter();

                // Gọi hàm đếm tối ưu đã bổ sung ở Lượt 1
                int previewLimit = 10000;
                long totalMatched = processInstanceRepository.countForBulkTerminatePreview(
                                environmentId, scopedProcessDefIds, f.getStatus(), f.getProcessDefinitionId(),
                                f.getProcessKey(), f.getBusinessKey(), f.getStartedByServiceId(),
                                f.getStartedAfter(), f.getStartedBefore(), f.getHasIncident(),
                                previewLimit + 1);

                return new BulkTerminatePreviewResponse(
                                (int) Math.min(totalMatched, previewLimit),
                                totalMatched > previewLimit);
        }

        @Override
        @Transactional(readOnly = true)
        public StreamingResponseBody exportListCsvStream(String environment,
                        com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest.Filter filter) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Lấy danh sách dòng dữ liệu phẳng từ Repository chuyên dụng
                List<Map<String, Object>> rows = processInstanceRepository.fetchRowsForExport(
                                environmentId,
                                filter.getProcessDefinitionId(),
                                filter.getStartedAfter(),
                                filter.getStartedBefore());

                // Giới hạn cứng 10.000 dòng để bảo vệ hiệu năng máy chủ (Safety Guard)
                List<Map<String, Object>> limitedRows = rows.stream().limit(10000).toList();

                // Thiết lập Streaming Response Body trả về dữ liệu CSV tuần tự dạng luồng
                // (Chunked Stream)
                return outputStream -> {
                        try (var writer = new BufferedWriter(
                                        new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
                                // Ghi dòng tiêu đề
                                writer.write("instanceId,zeebeProcessInstanceKey,processDefinitionId,businessKey,status,startTime,endTime");
                                writer.newLine();

                                // Ghi tuần tự từng thực thể
                                for (Map<String, Object> row : limitedRows) {
                                        writer.write(String.format("%s,%s,%s,%s,%s,%s,%s",
                                                        row.getOrDefault("instanceId", ""),
                                                        row.getOrDefault("zeebeProcessInstanceKey", ""),
                                                        row.getOrDefault("processDefinitionId", ""),
                                                        escapeCsvField(row.getOrDefault("businessKey", "")),
                                                        row.getOrDefault("status", ""),
                                                        row.getOrDefault("startTime", ""),
                                                        row.getOrDefault("endTime", "")));
                                        writer.newLine();
                                }
                                writer.flush();
                        }
                };
        }

        @Override
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void terminateInNewTransaction(UUID environmentId, UUID instanceId, String reason, UUID terminatedBy,
                        Boolean notifyActiveWorkers) {
                terminateInstanceCore(environmentId, instanceId, reason, terminatedBy, notifyActiveWorkers);
        }

        private String escapeCsvField(Object value) {
                if (value == null)
                        return "";
                String str = value.toString();
                if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
                        return "\"" + str.replace("\"", "\"\"") + "\"";
                }
                return str;
        }

        // -------------------------------------------------------------------------------
        // Private helpers
        // -------------------------------------------------------------------------------

        private UUID resolveEnvironmentId(String environmentName) {
                // Step 1: Query targeted environment ID using SQL query
                return (UUID) entityManager.createNativeQuery("SELECT id FROM environments WHERE name = :name")
                                .setParameter("name", environmentName).getSingleResult();
        }

        private long countOpenIncidents(UUID processInstanceId) {
                // Step 1: Count active incidents linked to this process instance ID
                return ((Number) entityManager.createNativeQuery(
                                "SELECT COUNT(*) FROM incidents WHERE process_instance_id = :id AND status = 'open'")
                                .setParameter("id", processInstanceId).getSingleResult()).longValue();
        }

        private ProcessInstanceListItemResponse toListItemResponse(ProcessInstanceEntity entity) {
                // Step 1: Map fields and fetch started by display name
                ProcessDefinitionEntity pd = processDefinitionRepository.findById(entity.getProcessDefinitionId())
                                .orElse(null);
                String startedByName = null;
                if ("user".equals(entity.getStartedByType()) && entity.getStartedByUserId() != null) {
                        UserEntity user = userRepository.findById(entity.getStartedByUserId()).orElse(null);
                        startedByName = user == null ? null : user.getDisplayName();
                } else if ("service".equals(entity.getStartedByType()) && entity.getStartedByServiceId() != null) {
                        ServiceEntity service = serviceRepository.findById(entity.getStartedByServiceId()).orElse(null);
                        startedByName = service == null ? null : service.getDisplayName();
                }

                // Step 2: Construct response DTO converting timestamps to Instant
                ProcessInstanceListItemResponse dto = new ProcessInstanceListItemResponse();
                dto.setId(entity.getId());
                dto.setZeebeProcessInstanceKey(entity.getZeebeProcessInstanceKey());
                dto.setProcessDefinitionId(entity.getProcessDefinitionId());
                dto.setProcessKey(pd == null ? null : pd.getBpmnProcessId());
                dto.setProcessName(pd == null ? null : pd.getName());
                dto.setProcessVersion(entity.getProcessVersion());
                dto.setBusinessKey(entity.getBusinessKey());
                dto.setStatus(entity.getStatus());
                dto.setStartedByType(entity.getStartedByType());
                dto.setStartedByName(startedByName);
                dto.setOpenIncidentCount((int) countOpenIncidents(entity.getId()));
                dto.setStartTime(entity.getStartTime() != null ? entity.getStartTime() : null);
                dto.setEndTime(entity.getEndTime() != null ? entity.getEndTime() : null);
                return dto;
        }

        private ProcessInstanceResponse toBasicResponse(ProcessInstanceEntity entity) {
                // Step 1: Construct response DTO converting timestamps to Instant
                ProcessInstanceResponse dto = new ProcessInstanceResponse();
                dto.setInstanceId(entity.getId());
                dto.setZeebeProcessInstanceKey(entity.getZeebeProcessInstanceKey());
                dto.setProcessDefinitionId(entity.getProcessDefinitionId());
                dto.setProcessVersion(entity.getProcessVersion());
                dto.setBusinessKey(entity.getBusinessKey());
                dto.setStatus(entity.getStatus());
                dto.setStartedByType(entity.getStartedByType());
                dto.setStartTime(entity.getStartTime() != null ? entity.getStartTime() : null);
                return dto;
        }

        private String toCamelCase(String snake) {
                // Step 1: Map snake_case to camelCase
                String[] parts = snake.split("_");
                StringBuilder sb = new StringBuilder(parts[0]);
                for (int i = 1; i < parts.length; i++) {
                        sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
                }
                return sb.toString();
        }

        private void writeAuditLog(String action, String resourceType, String resourceId,
                        Map<String, Object> before, Map<String, Object> after, String reason) {
                auditLogWriter.write(null, action, resourceType, resourceId, null, before, after, reason);
        }

        private String toJson(Map<String, Object> map) {
                // Step 1: Serialize Map payload to JSON string representation
                if (map == null)
                        return null;
                try {
                        return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(map);
                } catch (Exception e) {
                        return "{}";
                }
        }

        private ScopedPrincipal currentPrincipal() {
                // Step 1: Retrieve current active ScopedPrincipal context from security filter
                // chain
                return authContextService.getCurrentUser()
                                .map(user -> (ScopedPrincipal) user)
                                .orElseGet(() -> authContextService.requireCurrentServicePrincipal());
        }

        @Override
        @Transactional
        public BulkTerminateResponse bulkTerminate(String environment, BulkTerminateProcessInstanceRequest request) {
                UUID environmentId = resolveEnvironmentId(environment);

                // Step 1: enforce confirm=true + reason (BR-003, high-risk action)
                if (!Boolean.TRUE.equals(request.getConfirm())) {
                        throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED);
                }
                if (request.getReason() == null || request.getReason().isBlank()) {
                        throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "reason is required");
                }

                // Step 2: resolve caller and team-scope filter (null = platform_admin, no
                // restriction)
                ScopedPrincipal principal = currentPrincipal();
                Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(principal);
                List<UUID> scopedProcessDefIds = scopeTeamIds == null ? null
                                : processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);

                // Step 3: resolve matching instance IDs (capped at BULK_MAX_MATCH)
                BulkTerminateProcessInstanceRequest.Filter f = request.getFilter() == null
                                ? new BulkTerminateProcessInstanceRequest.Filter()
                                : request.getFilter();
                List<UUID> matchedIds = processInstanceRepository.findInstanceIdsForBulkTerminate(
                                environmentId, scopedProcessDefIds,
                                f.getStatus(), f.getProcessDefinitionId(), f.getProcessKey(), f.getBusinessKey(),
                                f.getStartedByServiceId(), f.getStartedAfter(), f.getStartedBefore(),
                                f.getHasIncident(),
                                BULK_MAX_MATCH);
                int matched = matchedIds.size();

                // Step 4: sync path — process immediately when the batch is small
                if (matched <= BULK_SYNC_LIMIT) {
                        int affected = executeBulkTerminate(environmentId, matchedIds, request.getReason(),
                                        principal.getId(), request.getNotifyActiveWorkers());
                        writeBulkAuditLog(environmentId, "sync", matched, affected, null, request.getReason(), f);
                        return BulkTerminateResponse.builder()
                                        .mode("sync")
                                        .matchedCount(matched)
                                        .affectedCount(affected)
                                        .build();
                }

                // Step 5: async path — persist a background job for BulkTerminateWorker to
                // process
                BackgroundJobEntity job = new BackgroundJobEntity();
                job.setJobType("bulk_terminate");
                job.setStatus("queued");
                job.setPayload(buildBulkTerminatePayload(environmentId, matchedIds, request));
                job.setCreatedBy(principal.getId());
                job.setCreatedAt(Instant.now());
                BackgroundJobEntity saved = backgroundJobRepository.save(job);

                writeBulkAuditLog(environmentId, "async", matched, null, saved.getId(), request.getReason(), f);

                return BulkTerminateResponse.builder()
                                .mode("async")
                                .matchedCount(matched)
                                .backgroundJobId(saved.getId())
                                .build();
        }

        @Override
        public int executeBulkTerminate(UUID environmentId, List<UUID> instanceIds, String reason, UUID terminatedBy,
                        Boolean notifyActiveWorkers) {
                int success = 0;
                for (UUID id : instanceIds) {
                        try {
                                // REQUIRES_NEW: each instance commits independently so partial failures are
                                // isolated
                                perInstanceTxTemplate.execute(status -> {
                                        terminateInstanceCore(environmentId, id, reason, terminatedBy,
                                                        notifyActiveWorkers);
                                        return null;
                                });
                                success++;
                        } catch (Exception e) {
                                // Do not abort the batch on a single failure — record and continue
                                log.warn("Bulk terminate: instance {} failed: {}", id, e.getMessage());
                        }
                }
                return success;
        }

        /**
         * Shared core logic used by both single terminate (UC-19) and bulk terminate
         * (US-015 extended).
         * Does not read HTTP principal — caller supplies terminatedBy.
         */
        private void terminateInstanceCore(UUID environmentId, UUID id, String reason, UUID terminatedBy,
                        Boolean notifyActiveWorkers) {

                // Step 1: load and validate the target is still terminatable
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                if (List.of("completed", "terminated").contains(instance.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED);
                }

                // Step 2: dispatch Zeebe CancelProcessInstanceCommand (StatusRuntimeException
                // on failure)
                zeebeCommandService.cancelProcessInstance(instance.getZeebeProcessInstanceKey());

                // Step 3: update shadow record to terminated
                instance.setStatus("terminated");
                instance.setEndTime(Instant.now());
                instance.setTerminateReason(reason);
                instance.setTerminatedBy(terminatedBy);
                processInstanceRepository.save(instance);

                // Step 4: close pending/locked jobs and open incidents belonging to this
                // instance
                jobRepository.bulkFailPendingAndLockedByProcessInstanceId(id);
                incidentRepository.bulkResolveOpenByProcessInstanceId(id, "Instance terminated");

                // Step 5: append-only per-instance audit log
                writeAuditLog("instance.terminate", "process_instance", id.toString(),
                                Map.of("status", "running"), Map.of("status", "terminated"), reason);

                // notifyActiveWorkers is a hint reserved for future JobGateway push
                // notification (US-015 Scenario 2).
                // Currently a no-op: worker services detect terminated instances via
                // getInstanceStatus (UC-65).
        }

        private Map<String, Object> buildBulkTerminatePayload(UUID environmentId, List<UUID> matchedIds,
                        BulkTerminateProcessInstanceRequest request) {
                // Serialize as plain JSON-friendly types so BackgroundJobEntity.payload (jsonb)
                // can round-trip
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("environmentId", environmentId.toString());
                payload.put("instanceIds", matchedIds.stream().map(UUID::toString).toList());
                payload.put("reason", request.getReason());
                payload.put("notifyActiveWorkers", request.getNotifyActiveWorkers());
                return payload;
        }

        private void writeBulkAuditLog(UUID envId, String mode, int matched, Integer affected,
                        UUID backgroundJobId, String reason, BulkTerminateProcessInstanceRequest.Filter filter) {
                // One audit entry summarising the bulk operation (per-instance entries are
                // written by the core method)
                Map<String, Object> after = new LinkedHashMap<>();
                after.put("mode", mode);
                after.put("matched_count", matched);
                if (affected != null)
                        after.put("affected_count", affected);
                if (backgroundJobId != null)
                        after.put("background_job_id", backgroundJobId.toString());
                after.put("filter", filter);
                auditLogWriter.write(envId, "instance.bulk_terminate", "process_instance_batch",
                                envId.toString(), null, null, after, reason);
        }
}