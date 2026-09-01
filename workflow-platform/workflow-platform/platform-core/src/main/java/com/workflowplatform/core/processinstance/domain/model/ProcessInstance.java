package com.workflowplatform.core.processinstance.domain.model;

import com.workflowplatform.core.processinstance.domain.valueobject.*;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class ProcessInstance {
    private final ProcessInstanceId id;
    private final EnvironmentId environmentId;
    private final ProcessDefinitionId processDefinitionId;
    private final ProcessDefinitionVersion processDefinitionVersion;
    private final ProcessKey processKey;
    private final BusinessKey businessKey;
    private final ZeebeProcessInstanceKey zeebeProcessInstanceKey;
    private final ProcessInstanceStatus status;
    private final ProcessInstanceStartedByType startedByType;
    private final UUID startedByUserId;
    private final UUID startedByServiceId;
    private final Instant startTime;
    private final Instant endTime;
    private final String terminateReason;
    private final Map<String, Object> variables;

    private ProcessInstance(ProcessInstanceId id, EnvironmentId environmentId, ProcessDefinitionId processDefinitionId,
        ProcessDefinitionVersion processDefinitionVersion, ProcessKey processKey, BusinessKey businessKey,
        ZeebeProcessInstanceKey zeebeProcessInstanceKey, ProcessInstanceStatus status, ProcessInstanceStartedByType startedByType,
        UUID startedByUserId, UUID startedByServiceId, Instant startTime, Instant endTime, String terminateReason, Map<String,Object> variables) {
        this.id = Objects.requireNonNull(id); this.environmentId = Objects.requireNonNull(environmentId); this.processDefinitionId = Objects.requireNonNull(processDefinitionId);
        this.processDefinitionVersion = Objects.requireNonNull(processDefinitionVersion); this.processKey = Objects.requireNonNull(processKey); this.businessKey = businessKey;
        this.zeebeProcessInstanceKey = Objects.requireNonNull(zeebeProcessInstanceKey); this.status = Objects.requireNonNull(status); this.startedByType = Objects.requireNonNull(startedByType);
        this.startedByUserId = startedByUserId; this.startedByServiceId = startedByServiceId; this.startTime = Objects.requireNonNull(startTime); this.endTime = endTime; this.terminateReason = terminateReason; this.variables = variables == null ? Map.of() : Map.copyOf(variables);
    }

    public static ProcessInstance create(UUID environmentId, UUID processDefinitionId, int version, String processKey, String businessKey, Long zeebeKey, String startedByType, UUID userId, UUID serviceId, Map<String,Object> variables, Instant now) {
        return new ProcessInstance(ProcessInstanceId.of(UUID.randomUUID()), EnvironmentId.of(environmentId), ProcessDefinitionId.of(processDefinitionId), ProcessDefinitionVersion.of(version), ProcessKey.of(processKey), BusinessKey.of(businessKey), ZeebeProcessInstanceKey.of(zeebeKey), ProcessInstanceStatus.RUNNING, ProcessInstanceStartedByType.from(startedByType), userId, serviceId, now, null, null, variables);
    }
    public static ProcessInstance reconstitute(UUID id, UUID environmentId, UUID processDefinitionId, int version, String processKey, String businessKey, Long zeebeKey, String status, String startedByType, UUID userId, UUID serviceId, Instant startTime, Instant endTime, String terminateReason, Map<String,Object> variables) {
        return new ProcessInstance(ProcessInstanceId.of(id), EnvironmentId.of(environmentId), ProcessDefinitionId.of(processDefinitionId), ProcessDefinitionVersion.of(version), ProcessKey.of(processKey), BusinessKey.of(businessKey), ZeebeProcessInstanceKey.of(zeebeKey), ProcessInstanceStatus.from(status), ProcessInstanceStartedByType.from(startedByType), userId, serviceId, startTime, endTime, terminateReason, variables);
    }
    public ProcessInstance suspend() { return transition(ProcessInstanceStatus.SUSPENDED, null, null); }
    public ProcessInstance resume() { return transition(ProcessInstanceStatus.RUNNING, null, null); }
    public ProcessInstance terminate(String reason, Instant now) { return transition(ProcessInstanceStatus.TERMINATED, now, TerminationReason.of(reason).value()); }
    public ProcessInstance complete(Instant now) { return transition(ProcessInstanceStatus.COMPLETED, now, null); }
    private ProcessInstance transition(ProcessInstanceStatus next, Instant end, String reason) { return new ProcessInstance(id, environmentId, processDefinitionId, processDefinitionVersion, processKey, businessKey, zeebeProcessInstanceKey, next, startedByType, startedByUserId, startedByServiceId, startTime, end == null ? endTime : end, reason == null ? terminateReason : reason, variables); }
    public ProcessInstanceId id(){return id;} public EnvironmentId environmentId(){return environmentId;} public ProcessDefinitionId processDefinitionId(){return processDefinitionId;} public ProcessDefinitionVersion processDefinitionVersion(){return processDefinitionVersion;} public ProcessKey processKey(){return processKey;} public BusinessKey businessKey(){return businessKey;} public ZeebeProcessInstanceKey zeebeProcessInstanceKey(){return zeebeProcessInstanceKey;} public ProcessInstanceStatus status(){return status;} public ProcessInstanceStartedByType startedByType(){return startedByType;} public UUID startedByUserId(){return startedByUserId;} public UUID startedByServiceId(){return startedByServiceId;} public Instant startTime(){return startTime;} public Instant endTime(){return endTime;} public String terminateReason(){return terminateReason;} public Map<String,Object> variables(){return variables;}
}
