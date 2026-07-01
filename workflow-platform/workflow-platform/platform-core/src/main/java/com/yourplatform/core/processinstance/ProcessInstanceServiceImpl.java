package com.yourplatform.core.processinstance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.kafka.KafkaProducerService;
import com.yourplatform.core.infrastructure.kafka.events.ProcessInstanceStartedEvent;
import com.yourplatform.core.infrastructure.kafka.events.ProcessInstanceTerminatedEvent;
import com.yourplatform.core.infrastructure.redis.CacheService;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.integration.ServiceEntity;
import com.yourplatform.core.integration.ServiceRepository;
import com.yourplatform.core.integration.ServiceTopicPermissionRepository;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.incident.IncidentRepository;
import com.yourplatform.core.processdefinition.ProcessDefinitionEntity;
import com.yourplatform.core.processdefinition.ProcessDefinitionRepository;
import com.yourplatform.core.processdefinition.ProcessDefinitionVersionRepository;
import com.yourplatform.core.processinstance.dto.*;
import com.yourplatform.core.auditlog.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
* Implements UC-13 -> UC-23. All Zeebe interaction is delegated to
* { @link ZeebeCommandService }; suspend/resume are platform-only state
* transitions (no engine call), per DB spec section 3.3.
*/
@Service
@RequiredArgsConstructor
public class ProcessInstanceServiceImpl implements ProcessInstanceService {

    private static final String SUSPEND_REGISTRY_PREFIX = "instance-suspended:";

    private final ProcessInstanceRepository processInstanceRepository;
    private final ProcessInstanceElementRepository processInstanceElementRepository;
    private final ProcessInstanceVariableRepository processInstanceVariableRepository;
    private final InstanceTokenMoveRepository instanceTokenMoveRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;
    private final ProcessDefinitionVersionRepository processDefinitionVersionRepository;
    private final JobRepository jobRepository;
    private final IncidentRepository incidentRepository;
    private final ServiceRepository serviceRepository;
    private final ServiceTopicPermissionRepository serviceTopicPermissionRepository;
    private final AuditLogRepository auditLogRepository;

    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final KafkaProducerService kafkaProducerService;
    private final CacheService cacheService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ProcessInstanceResponse start(String environment, StartProcessInstanceRequest request) {
        // Step 1: resolve environment and the target process definition
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity processDefinition = processDefinitionRepository
        .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, request.getProcessKey())
        .orElseThrow(() - > BusinessException.of(ErrorCode.PROCESS_NOT_FOUND, "Process not found"));
        if ("suspended".equals(processDefinition.getStatus()) || "archived".equals(processDefinition.getStatus())) {
            throw BusinessException.of(ErrorCode.PROCESS_SUSPENDED, "Process is suspended or archived");
        }

        // Step 2: authorize the caller depending on whether it's a user or a satellite service
        String startedByType;
        UUID startedByUserId = null;
        UUID startedByServiceId = null;
        Optional<CurrentUser> currentUser = authContextService.getCurrentUser();
        if (currentUser.isPresent()) {
            scopeGuard.assertInScope(currentUser.get(), processDefinition.getOwnerTeamId());
            startedByType = "user";
            startedByUserId = currentUser.get().getId();
        } else {
            CurrentServicePrincipal service = authContextService.requireCurrentServicePrincipal();
            ServiceEntity serviceEntity = serviceRepository.findById(service.getId())
                    .filter(s -> "active".equals(s.getStatus()))
                    .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_AUTHORIZED, "Service is not active"));
            boolean authorized = serviceTopicPermissionRepository.existsActivePermissionForProcess(service.getId(), processDefinition.getId());
            if (!authorized) {
                throw BusinessException.of(ErrorCode.SERVICE_NOT_AUTHORIZED, "Service not authorized to start this process");
            }
            startedByType = "service";
            startedByServiceId = serviceEntity.getId();
        }

        // Step 3: resolve the Zeebe process definition key for the latest platform version
        ProcessDefinitionVersionEntity latestVersion = processDefinitionVersionRepository
                .findByProcessDefinitionIdAndVersionNumber(processDefinition.getId(), processDefinition.getLatestVersion())
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND, "Latest version metadata missing"));

        // Step 4: merge business key into variables (Zeebe has no native businessKey field)
        Map<String, Object> variables = new HashMap<>(request.getVariables() == null ? Map.of() : request.getVariables());
        if (request.getBusinessKey() != null) {
            variables.put("businessKey", request.getBusinessKey());
        }

        // Step 5: dispatch CreateProcessInstanceCommand via the shared Zeebe service
        long zeebeInstanceKey = zeebeCommandService.createProcessInstance(latestVersion.getZeebeProcessDefinitionKey(), variables);

        // Step 6: persist the shadow record immediately (Sync Consumer will later reconcile it)
        ProcessInstanceEntity instance = new ProcessInstanceEntity();
        instance.setEnvironmentId(environmentId);
        instance.setZeebeProcessInstanceKey(zeebeInstanceKey);
        instance.setProcessDefinitionId(processDefinition.getId());
        instance.setProcessVersion(processDefinition.getLatestVersion());
        instance.setStatus("running");
        instance.setStartedByType(startedByType);
        instance.setStartedByUserId(startedByUserId);
        instance.setStartedByServiceId(startedByServiceId);
        instance.setBusinessKey(request.getBusinessKey());
        instance.setInitialVariables(writeJson(variables));
        instance.setStartTime(OffsetDateTime.now());
        instance = processInstanceRepository.save(instance);

        // Step 7: write audit log and publish the domain event for webhook/alert fan-out
        auditLogWriter.write(environmentId, "instance.start", "process_instance", instance.getId().toString(), request.getProcessKey(),
                null, Map.of("processKey", request.getProcessKey(), "businessKey", String.valueOf(request.getBusinessKey()),
                        "startedByType", startedByType), null);
        kafkaProducerService.publish(new ProcessInstanceStartedEvent(environmentId, instance.getId(), request.getProcessKey(), request.getBusinessKey()));

        // Step 8: build and return the response DTO
        return toResponse(instance, processDefinition.getBpmnProcessId());
    }

    @Override
    public PageResponse<ProcessInstanceListItemResponse> list(String environment, Integer page, Integer pageSize, List<String> status,
                                                                UUID processDefinitionId, String processKey, String businessKey,
                                                                UUID startedByServiceId, OffsetDateTime startedAfter, OffsetDateTime startedBefore,
                                                                Boolean hasIncident, String sortBy, String sortDir) {
        // Step 1: resolve environment and caller scope
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: resolve process key -> process definition id filter, if given
        UUID resolvedProcessDefinitionId = processDefinitionId;
        if (resolvedProcessDefinitionId == null && processKey != null) {
            resolvedProcessDefinitionId = processDefinitionRepository
                    .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, processKey)
                    .map(ProcessDefinitionEntity::getId).orElse(null);
        }

        // Step 3: build the dynamic query specification
        Specification<ProcessInstanceEntity> spec = (root, query, cb) -> cb.equal(root.get("environmentId"), environmentId);
        if (scopeTeamIds != null) {
            List<UUID> allowedProcessIds = processDefinitionRepository.findIdsByOwnerTeamIdIn(scopeTeamIds);
            spec = spec.and((root, query, cb) -> root.get("processDefinitionId").in(allowedProcessIds));
        }
        if (status != null && !status.isEmpty()) {
            spec = spec.and((root, query, cb) -> root.get("status").in(status));
        }
        if (resolvedProcessDefinitionId != null) {
            UUID pdId = resolvedProcessDefinitionId;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("processDefinitionId"), pdId));
        }
        if (businessKey != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("businessKey"), businessKey));
        }
        if (startedByServiceId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("startedByServiceId"), startedByServiceId));
        }
        if (startedAfter != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startTime"), startedAfter));
        }
        if (startedBefore != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("startTime"), startedBefore));
        }
        if (Boolean.TRUE.equals(hasIncident)) {
            List<UUID> withIncident = incidentRepository.findDistinctProcessInstanceIdsByStatus("open");
            spec = spec.and((root, query, cb) -> root.get("id").in(withIncident));
        }

        // Step 4: execute paginated query
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = processInstanceRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by(direction, sortBy)));

        // Step 5: enrich rows with process name/key and open-incident count (batch)
        List<UUID> ids = pageResult.getContent().stream().map(ProcessInstanceEntity::getId).collect(Collectors.toList());
        Map<UUID, Long> incidentCounts = incidentRepository.countOpenByProcessInstanceIdIn(ids).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], r -> (Long) r[1]));

        return PageResponse.fromPage(pageResult, entity -> {
            ProcessDefinitionEntity pd = processDefinitionRepository.findById(entity.getProcessDefinitionId()).orElse(null);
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
            dto.setOpenIncidentCount(incidentCounts.getOrDefault(entity.getId(), 0L).intValue());
            dto.setStartTime(entity.getStartTime());
            dto.setEndTime(entity.getEndTime());
            return dto;
        });
    }

    @Override
    public ProcessInstanceDetailResponse getById(String environment, UUID id, Boolean includeVariables, Boolean includeActiveElements) {
        // Step 1: load + scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertReadAccess(instance);
        ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId()).orElseThrow();

        ProcessInstanceDetailResponse response = new ProcessInstanceDetailResponse();
        response.setId(instance.getId());
        response.setZeebeProcessInstanceKey(instance.getZeebeProcessInstanceKey());
        response.setProcessDefinitionId(instance.getProcessDefinitionId());
        response.setProcessKey(pd.getBpmnProcessId());
        response.setProcessName(pd.getName());
        response.setProcessVersion(instance.getProcessVersion());
        response.setBusinessKey(instance.getBusinessKey());
        response.setStatus(instance.getStatus());
        response.setStartedByType(instance.getStartedByType());
        response.setStartTime(instance.getStartTime());
        response.setEndTime(instance.getEndTime());
        response.setTerminateReason(instance.getTerminateReason());

        // Step 2: active elements — from the shadow table, not Zeebe
        if (Boolean.TRUE.equals(includeActiveElements)) {
            response.setActiveElements(processInstanceElementRepository.findByProcessInstanceIdAndState(id, "active"));
            response.setActiveJobs(jobRepository.findByProcessInstanceIdAndStatusIn(id, List.of("pending", "locked")));
        }

        // Step 3: variables — from the shadow table, client merges by scope if needed
        if (Boolean.TRUE.equals(includeVariables)) {
            response.setVariables(processInstanceVariableRepository.findByProcessInstanceId(id));
        }

        // Step 4: open incidents
        response.setOpenIncidents(incidentRepository.findByProcessInstanceIdAndStatus(id, "open"));

        return response;
    }

    @Override
    @Transactional
    public ProcessInstanceResponse suspend(String environment, UUID id) {
        // Step 1: load, scope-check, validate state
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertWriteAccess(instance);
        if (!"running".equals(instance.getStatus())) {
            throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING, "Instance is not running");
        }

        // Step 2: platform-only status change — no Zeebe call, per DB spec section 3.3
        instance.setStatus("suspended");
        processInstanceRepository.save(instance);

        // Step 3: flag the instance in the Job Gateway's suspend registry so dispatch skips it
        cacheService.set(SUSPEND_REGISTRY_PREFIX + instance.getZeebeProcessInstanceKey(), true, Duration.ofDays(30));

        // Step 4: audit log
        auditLogWriter.write(environmentId, "instance.suspend", "process_instance", id.toString(), instance.getBusinessKey(),
            Map.of("status", "running"), Map.of("status", "suspended"), null);

        return toResponse(instance, null);
    }

    @Override
    @Transactional
    public ProcessInstanceResponse resume(String environment, UUID id) {
        // Step 1: load, scope-check, validate state
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertWriteAccess(instance);
        if (!"suspended".equals(instance.getStatus())) {
            throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING, "Instance is not suspended");
        }

        // Step 2: platform-only status change
        instance.setStatus("running");
        processInstanceRepository.save(instance);

        // Step 3: remove the suspend flag so the Job Gateway resumes dispatching
        cacheService.evict(SUSPEND_REGISTRY_PREFIX + instance.getZeebeProcessInstanceKey());

        // Step 4: audit log
        auditLogWriter.write(environmentId, "instance.resume", "process_instance", id.toString(), instance.getBusinessKey(),
            Map.of("status", "suspended"), Map.of("status", "running"), null);

        return toResponse(instance, null);
    }

    @Override
    @Transactional
    public ProcessInstanceResponse terminate(String environment, UUID id, TerminateProcessInstanceRequest request) {
        // Step 1: load, scope-check, validate state
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertWriteAccess(instance);
        if (List.of("completed", "terminated").contains(instance.getStatus())) {
            throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED, "Instance already ended");
        }

        // Step 2: cancel on Zeebe
        zeebeCommandService.cancelProcessInstance(instance.getZeebeProcessInstanceKey());

        // Step 3: notify active workers so they discard results for now-dead jobs
        boolean notify = request.getNotifyActiveWorkers() == null || request.getNotifyActiveWorkers();
        if (notify) {
            jobRepository.findByProcessInstanceIdAndStatusIn(id, List.of("locked")).forEach(job ->
                kafkaProducerService.publishRaw("platform.job.terminated-notice", job.getZeebeJobKey().toString(),
                    writeJson(Map.of("instanceId", id, "jobId", job.getId(), "event", "instance.terminated"))));
        }

        // Step 4: update platform DB
        instance.setStatus("terminated");
        instance.setEndTime(OffsetDateTime.now());
        instance.setTerminateReason(request.getReason());
        CurrentUser currentUser = authContextService.getCurrentUser().orElse(null);
        instance.setTerminatedBy(currentUser == null ? null : currentUser.getId());
        processInstanceRepository.save(instance);
        jobRepository.bulkFailPendingAndLockedByProcessInstanceId(id);
        incidentRepository.bulkResolveOpenByProcessInstanceId(id, "Instance terminated");

        // Step 5: audit log + domain event
        auditLogWriter.write(environmentId, "instance.terminate", "process_instance", id.toString(), instance.getBusinessKey(),
            Map.of("status", "running"), Map.of("status", "terminated"), request.getReason());
        kafkaProducerService.publish(new ProcessInstanceTerminatedEvent(environmentId, id, request.getReason()));

        return toResponse(instance, null);
    }

    @Override
    public ProcessInstanceHistoryResponse getHistory(String environment, UUID id) {
        // Step 1: load (allow already-ended instances) + scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertReadAccess(instance);
        ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId()).orElseThrow();

        // Step 2: element history from the shadow table
        var elementHistory = processInstanceElementRepository.findByProcessInstanceIdOrderByEnteredAtAsc(id);

        // Step 3: variable history from audit_logs (only manual overrides are tracked as "history")
        var variableHistory = auditLogRepository.findByResourceTypeAndResourceIdAndAction(
            "process_instance", id.toString(), "instance.variable_update");

        // Step 4: incident history
        var incidentHistory = incidentRepository.findByProcessInstanceIdOrderByCreatedAtAsc(id);

        // Step 5: admin actions (everything except variable updates, already covered above)
        var adminActions = auditLogRepository.findByResourceTypeAndResourceIdAndActionNot(
            "process_instance", id.toString(), "instance.variable_update");

        // Step 6: assemble the response
        ProcessInstanceHistoryResponse response = new ProcessInstanceHistoryResponse();
        response.setInstanceId(id);
        response.setProcessKey(pd.getBpmnProcessId());
        response.setBusinessKey(instance.getBusinessKey());
        response.setStartTime(instance.getStartTime());
        response.setEndTime(instance.getEndTime());
        response.setStatus(instance.getStatus());
        response.setElementHistory(elementHistory);
        response.setVariableHistory(variableHistory);
        response.setIncidentHistory(incidentHistory);
        response.setAdminActions(adminActions);
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> updateVariable(String environment, UUID id, UpdateVariableRequest request) {
        // Step 1: load, scope-check, validate state and confirmation
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertWriteAccess(instance);
        if (!List.of("running", "suspended").contains(instance.getStatus())) {
            throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING, "Instance is not running or suspended");
        }
        if (!Boolean.TRUE.equals(request.getConfirm())) {
            throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED, "confirm=true is required for this operation");
        }

        // Step 2: read the old value from the platform DB shadow table
        long scopeKey = request.getScopeElementInstanceKey() != null
        ? request.getScopeElementInstanceKey() : instance.getZeebeProcessInstanceKey();
        Object oldValue = processInstanceVariableRepository
        .findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(id, request.getVariableName(), scopeKey)
        .map(v -> readJson(v.getCurrentValue())).orElse(null);

        // Step 3: dispatch SetVariablesCommand to Zeebe
        boolean local = request.getScopeElementInstanceKey() != null;
        zeebeCommandService.setVariables(scopeKey, Map.of(request.getVariableName(), request.getNewValue()), local);

        // Step 4: write the audit log (Sync Consumer will later reconcile process_instance_variables)
        auditLogWriter.write(environmentId, "instance.variable_update", "process_instance", id.toString(), instance.getBusinessKey(),
            Map.of("value", oldValue), Map.of("value", request.getNewValue()), request.getReason());

        return Map.of("variableName", request.getVariableName(), "oldValue", oldValue,
            "newValue", request.getNewValue(), "changedAt", OffsetDateTime.now());
    }

    @Override
    @Transactional
    public Map<String, Object> moveToken(String environment, UUID id, MoveTokenRequest request) {
        // Step 1: load, scope-check, validate state and confirmation
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessInstanceEntity instance = loadOrThrow(environmentId, id);
        assertWriteAccess(instance);
        if (!List.of("running", "suspended", "incident").contains(instance.getStatus())) {
            throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING, "Instance is not in a movable state");
        }
        if (!Boolean.TRUE.equals(request.getConfirm())) {
            throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED, "confirm=true is required for this operation");
        }

        // Step 2: validate the source element instance is currently active
        var sourceElement = processInstanceElementRepository
        .findByProcessInstanceIdAndElementInstanceKeyAndState(id, request.getFromElementInstanceKey(), "active")
        .orElseThrow(() - > BusinessException.of(ErrorCode.ELEMENT_INSTANCE_NOT_FOUND,
                "from_element_instance_key not found or not active"));

        // Step 3: dispatch ModifyProcessInstanceCommand to Zeebe
        boolean cancelCurrent = request.getCancelCurrentToken() == null || request.getCancelCurrentToken();
        zeebeCommandService.modifyProcessInstance(instance.getZeebeProcessInstanceKey(), request.getToElementId(),
            cancelCurrent ? request.getFromElementInstanceKey() : null);

        // Step 4: record the token move in its dedicated audit table
        CurrentUser currentUser = authContextService.requireCurrentUser();
        InstanceTokenMoveEntity move = new InstanceTokenMoveEntity();
        move.setProcessInstanceId(id);
        move.setFromElementInstanceKey(request.getFromElementInstanceKey());
        move.setFromElementId(request.getFromElementId());
        move.setFromElementName(sourceElement.getElementName());
        move.setToElementId(request.getToElementId());
        move.setMoveReason(request.getReason());
        move.setMovedBy(currentUser.getId());
        move.setMovedAt(OffsetDateTime.now());
        instanceTokenMoveRepository.save(move);

        // Step 5: write the generic audit log too
        auditLogWriter.write(environmentId, "instance.token_move", "process_instance", id.toString(), instance.getBusinessKey(),
            Map.of("fromElementId", request.getFromElementId()), Map.of("toElementId", request.getToElementId()), request.getReason());

        return Map.of("instanceId", id, "fromElementInstanceKey", request.getFromElementInstanceKey(),
            "fromElementId", request.getFromElementId(), "toElementId", request.getToElementId(), "movedAt", move.getMovedAt());
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private ProcessInstanceEntity loadOrThrow(UUID environmentId, UUID id) {
        return processInstanceRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));
    }

    private void assertReadAccess(ProcessInstanceEntity instance) {
        ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId()).orElseThrow();
        authContextService.getCurrentUser().ifPresent(u -> scopeGuard.assertInScope(u, pd.getOwnerTeamId()));
    }

    private void assertWriteAccess(ProcessInstanceEntity instance) {
        ProcessDefinitionEntity pd = processDefinitionRepository.findById(instance.getProcessDefinitionId()).orElseThrow();
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, pd.getOwnerTeamId());
    }

    private ProcessInstanceResponse toResponse(ProcessInstanceEntity instance, String processKey) {
        ProcessInstanceResponse response = new ProcessInstanceResponse();
        response.setInstanceId(instance.getId());
        response.setZeebeProcessInstanceKey(instance.getZeebeProcessInstanceKey());
        response.setProcessKey(processKey);
        response.setProcessDefinitionId(instance.getProcessDefinitionId());
        response.setProcessVersion(instance.getProcessVersion());
        response.setBusinessKey(instance.getBusinessKey());
        response.setStatus(instance.getStatus());
        response.setStartedByType(instance.getStartedByType());
        response.setStartTime(instance.getStartTime());
        return response;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        }
        catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to serialize JSON payload");
        }
    }

    private Object readJson(String json) {
        try {
            return json == null ? null : objectMapper.readValue(json, Object.class);
        }
        catch (Exception ex) {
            return json;
        }
    }
}
