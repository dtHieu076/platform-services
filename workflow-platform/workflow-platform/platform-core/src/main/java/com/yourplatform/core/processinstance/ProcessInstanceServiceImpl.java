package com.yourplatform.core.processinstance;

import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.common.scope.ScopedPrincipal;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.integration.ServiceEntity;
import com.yourplatform.core.integration.ServiceRepository;
import com.yourplatform.core.integration.ServiceTopicPermissionRepository;
import com.yourplatform.core.integration.ServiceTopicPermissionRepositoryCustom;
import com.yourplatform.core.job.JobEntity;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.processdefinition.ProcessDefinitionEntity;
import com.yourplatform.core.processdefinition.ProcessDefinitionRepository;
import com.yourplatform.core.processdefinition.ProcessDefinitionVersionEntity;
import com.yourplatform.core.processdefinition.ProcessDefinitionVersionRepository;
import com.yourplatform.core.processinstance.dto.*;
import com.yourplatform.core.topic.TopicEntity;
import com.yourplatform.core.user.UserEntity;
import com.yourplatform.core.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Service implementation for managing Zeebe process instances.
 */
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
        private final com.yourplatform.core.common.audit.AuditLogWriter auditLogWriter;
        private final EntityManager entityManager;
        private final ObjectMapper objectMapper;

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
                                                ? instance.getStartTime().atOffset(ZoneOffset.UTC)
                                                : null)
                                .build();
        }

        @Override
        public PageResponse<ProcessInstanceListItemResponse> list(String environment, Integer page, Integer pageSize,
                        List<String> status, UUID processDefinitionId,
                        String processKey, String businessKey,
                        UUID startedByServiceId, OffsetDateTime startedAfter,
                        OffsetDateTime startedBefore, Boolean hasIncident,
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
                                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"),
                                                startedAfter.toInstant()));
                        }
                        if (startedBefore != null) {
                                predicates.add(cb.lessThanOrEqualTo(root.get("startTime"), startedBefore.toInstant()));
                        }
                        return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
                };

                String sortField = "start_time".equals(sortBy) || sortBy == null ? "startTime" : toCamelCase(sortBy);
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
                                        pi -> jobRepository.findByProcessInstanceIdAndStatusIn(pi.getId(),
                                                        List.of("pending")) != null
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
                // OffsetDateTime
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
                dto.setStartTime(instance.getStartTime() != null ? instance.getStartTime().atOffset(ZoneOffset.UTC)
                                : null);
                dto.setEndTime(instance.getEndTime() != null ? instance.getEndTime().atOffset(ZoneOffset.UTC) : null);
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
                                                                        ? e.getEnteredAt().atOffset(ZoneOffset.UTC)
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
                                                                                .atOffset(ZoneOffset.UTC)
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

                // Step 1: Load and verify targeted instance is running
                ProcessInstanceEntity instance = processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
                if (List.of("completed", "terminated").contains(instance.getStatus())) {
                        throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED);
                }

                // Step 2: Dispatch synchronous CancelProcessInstanceCommand to Zeebe
                zeebeCommandService.cancelProcessInstance(instance.getZeebeProcessInstanceKey());

                // Step 3: Update local entities state and cancel active locked jobs
                instance.setStatus("terminated");
                instance.setEndTime(Instant.now());
                instance.setTerminateReason(request.getReason());
                instance.setTerminatedBy(currentPrincipal().getId());
                processInstanceRepository.save(instance);

                entityManager.createNativeQuery(
                                "UPDATE jobs SET status='failed' WHERE process_instance_id = :id AND status IN ('pending','locked')")
                                .setParameter("id", id).executeUpdate();
                entityManager.createNativeQuery(
                                "UPDATE incidents SET status='resolved', resolution_note='Instance terminated' " +
                                                "WHERE process_instance_id = :id AND status = 'open'")
                                .setParameter("id", id).executeUpdate();

                // Step 4: Write cancellation event into system audit logs
                writeAuditLog("instance.terminate", "process_instance", id.toString(),
                                Map.of("status", "running"), Map.of("status", "terminated"), request.getReason());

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
                dto.setStartTime(instance.getStartTime() != null ? instance.getStartTime().atOffset(ZoneOffset.UTC)
                                : null);
                dto.setEndTime(instance.getEndTime() != null ? instance.getEndTime().atOffset(ZoneOffset.UTC) : null);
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
                                                                ? e.getEnteredAt().atOffset(ZoneOffset.UTC)
                                                                : null)
                                                .exitedAt(e.getExitedAt() != null
                                                                ? e.getExitedAt().atOffset(ZoneOffset.UTC)
                                                                : null)
                                                .build())
                                .toList();
                dto.setElementHistory(elementHistory);

                // Step 4: Map variable updates from system audit trail
                @SuppressWarnings("unchecked")
                List<Object[]> rawVariableHistory = (List<Object[]>) entityManager.createNativeQuery(
                                "SELECT variable_name, before_state, after_state, reason, created_at " +
                                                "FROM audit_logs WHERE resource_type='process_instance' AND resource_id=:id "
                                                +
                                                "AND action='instance.variable_update' ORDER BY created_at ASC")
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
                                                                                        .atOffset(ZoneOffset.UTC)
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
                                                "FROM incidents WHERE process_instance_id = :id ORDER BY created_at ASC")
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
                                                                                .atOffset(ZoneOffset.UTC)
                                                                : null)
                                                .resolutionNote((String) row[6])
                                                .build())
                                .toList();
                dto.setIncidentHistory(incidentHistory);

                // Step 6: Map administrator activities
                @SuppressWarnings("unchecked")
                List<Object[]> rawAdminActions = (List<Object[]>) entityManager.createNativeQuery(
                                "SELECT action, resource_name, actor_user_id, created_at, reason FROM audit_logs " +
                                                "WHERE resource_type='process_instance' AND resource_id=:id " +
                                                "AND action != 'instance.variable_update' ORDER BY created_at ASC")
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
                                                                                        .atOffset(ZoneOffset.UTC)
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

                // Step 2: Construct response DTO converting timestamps to OffsetDateTime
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
                dto.setStartTime(entity.getStartTime() != null ? entity.getStartTime().atOffset(ZoneOffset.UTC) : null);
                dto.setEndTime(entity.getEndTime() != null ? entity.getEndTime().atOffset(ZoneOffset.UTC) : null);
                return dto;
        }

        private ProcessInstanceResponse toBasicResponse(ProcessInstanceEntity entity) {
                // Step 1: Construct response DTO converting timestamps to OffsetDateTime
                ProcessInstanceResponse dto = new ProcessInstanceResponse();
                dto.setInstanceId(entity.getId());
                dto.setZeebeProcessInstanceKey(entity.getZeebeProcessInstanceKey());
                dto.setProcessDefinitionId(entity.getProcessDefinitionId());
                dto.setProcessVersion(entity.getProcessVersion());
                dto.setBusinessKey(entity.getBusinessKey());
                dto.setStatus(entity.getStatus());
                dto.setStartedByType(entity.getStartedByType());
                dto.setStartTime(entity.getStartTime() != null ? entity.getStartTime().atOffset(ZoneOffset.UTC) : null);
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
                // Step 1: Execute insert query to persist audit log record
                entityManager.createNativeQuery(
                                "INSERT INTO audit_logs (id, actor_type, actor_user_id, action, resource_type, resource_id, "
                                                +
                                                "before_state, after_state, reason, created_at) VALUES " +
                                                "(gen_random_uuid(), 'user', :userId, :action, :resourceType, :resourceId, "
                                                +
                                                "CAST(:before AS jsonb), CAST(:after AS jsonb), :reason, now())")
                                .setParameter("userId", currentPrincipal().getId())
                                .setParameter("action", action)
                                .setParameter("resourceType", resourceType)
                                .setParameter("resourceId", resourceId)
                                .setParameter("before", toJson(before))
                                .setParameter("after", toJson(after))
                                .setParameter("reason", reason)
                                .executeUpdate();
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
}