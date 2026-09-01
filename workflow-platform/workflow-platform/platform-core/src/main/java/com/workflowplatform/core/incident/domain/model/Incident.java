package com.workflowplatform.core.incident.domain.model;

import com.workflowplatform.core.incident.domain.valueobject.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Incident {
    private final IncidentId id;
    private final ZeebeIncidentKey zeebeIncidentKey;
    private final ProcessInstanceId processInstanceId;
    private final ProcessDefinitionId processDefinitionId;
    private final TopicId topicId;
    private final JobId jobId;
    private final ZeebeJobKey zeebeJobKey;
    private final ElementInstanceKey elementInstanceKey;
    private final ElementId elementId;
    private final IncidentType incidentType;
    private final IncidentMessage incidentMessage;
    private final IncidentStatus status;
    private final RetryAttemptCount retryAttempts;
    private final Instant lastRetryAt;
    private final Instant resolvedAt;
    private final UUID resolvedBy;
    private final String resolutionNote;
    private final Instant createdAt;

    private Incident(IncidentId id, ZeebeIncidentKey zeebeIncidentKey, ProcessInstanceId processInstanceId, ProcessDefinitionId processDefinitionId, TopicId topicId, JobId jobId, ZeebeJobKey zeebeJobKey, ElementInstanceKey elementInstanceKey, ElementId elementId, IncidentType incidentType, IncidentMessage incidentMessage, IncidentStatus status, RetryAttemptCount retryAttempts, Instant lastRetryAt, Instant resolvedAt, UUID resolvedBy, String resolutionNote, Instant createdAt) {
        this.id=Objects.requireNonNull(id); this.zeebeIncidentKey=zeebeIncidentKey; this.processInstanceId=Objects.requireNonNull(processInstanceId); this.processDefinitionId=processDefinitionId; this.topicId=topicId; this.jobId=jobId; this.zeebeJobKey=zeebeJobKey; this.elementInstanceKey=elementInstanceKey; this.elementId=elementId; this.incidentType=incidentType; this.incidentMessage=incidentMessage; this.status=Objects.requireNonNull(status); this.retryAttempts=Objects.requireNonNull(retryAttempts); this.lastRetryAt=lastRetryAt; this.resolvedAt=resolvedAt; this.resolvedBy=resolvedBy; this.resolutionNote=resolutionNote; this.createdAt=Objects.requireNonNull(createdAt);
    }
    public static Incident open(UUID id, Long zeebeIncidentKey, UUID processInstanceId, UUID processDefinitionId, UUID topicId, UUID jobId, Long zeebeJobKey, Long elementInstanceKey, String elementId, String incidentType, String message, Integer retryAttempts, Instant createdAt) {
        return new Incident(IncidentId.of(id), zeebeIncidentKey==null?null:ZeebeIncidentKey.of(zeebeIncidentKey), ProcessInstanceId.of(processInstanceId), processDefinitionId==null?null:ProcessDefinitionId.of(processDefinitionId), topicId==null?null:TopicId.of(topicId), jobId==null?null:JobId.of(jobId), zeebeJobKey==null?null:ZeebeJobKey.of(zeebeJobKey), elementInstanceKey==null?null:ElementInstanceKey.of(elementInstanceKey), elementId==null?null:ElementId.of(elementId), incidentType==null?null:IncidentType.of(incidentType), IncidentMessage.of(message), IncidentStatus.OPEN, RetryAttemptCount.of(retryAttempts), null, null, null, null, createdAt);
    }
    public static Incident reconstitute(UUID id, Long zeebeIncidentKey, UUID processInstanceId, UUID processDefinitionId, UUID topicId, UUID jobId, Long zeebeJobKey, Long elementInstanceKey, String elementId, String incidentType, String message, String status, Integer retryAttempts, Instant lastRetryAt, Instant resolvedAt, UUID resolvedBy, String resolutionNote, Instant createdAt) {
        return new Incident(IncidentId.of(id), zeebeIncidentKey==null?null:ZeebeIncidentKey.of(zeebeIncidentKey), ProcessInstanceId.of(processInstanceId), processDefinitionId==null?null:ProcessDefinitionId.of(processDefinitionId), topicId==null?null:TopicId.of(topicId), jobId==null?null:JobId.of(jobId), zeebeJobKey==null?null:ZeebeJobKey.of(zeebeJobKey), elementInstanceKey==null?null:ElementInstanceKey.of(elementInstanceKey), elementId==null?null:ElementId.of(elementId), incidentType==null?null:IncidentType.of(incidentType), IncidentMessage.of(message), IncidentStatus.from(status), RetryAttemptCount.of(retryAttempts), lastRetryAt, resolvedAt, resolvedBy, resolutionNote, createdAt);
    }
    public Incident retry(Instant now) { ensureNotResolved(); return new Incident(id,zeebeIncidentKey,processInstanceId,processDefinitionId,topicId,jobId,zeebeJobKey,elementInstanceKey,elementId,incidentType,incidentMessage,IncidentStatus.RETRYING,retryAttempts.increment(),now,resolvedAt,resolvedBy,resolutionNote,createdAt); }
    public Incident resolve(UUID actorId, String note, Instant now) { ensureNotResolved(); return new Incident(id,zeebeIncidentKey,processInstanceId,processDefinitionId,topicId,jobId,zeebeJobKey,elementInstanceKey,elementId,incidentType,incidentMessage,IncidentStatus.RESOLVED,retryAttempts,lastRetryAt,now,actorId,ResolutionNote.of(note).value(),createdAt); }
    private void ensureNotResolved() { if (status.resolved()) throw new IllegalStateException("INCIDENT_ALREADY_RESOLVED"); }
    public IncidentId id(){return id;} public ZeebeIncidentKey zeebeIncidentKey(){return zeebeIncidentKey;} public ProcessInstanceId processInstanceId(){return processInstanceId;} public ProcessDefinitionId processDefinitionId(){return processDefinitionId;} public TopicId topicId(){return topicId;} public JobId jobId(){return jobId;} public ZeebeJobKey zeebeJobKey(){return zeebeJobKey;} public ElementInstanceKey elementInstanceKey(){return elementInstanceKey;} public ElementId elementId(){return elementId;} public IncidentType incidentType(){return incidentType;} public IncidentMessage incidentMessage(){return incidentMessage;} public IncidentStatus status(){return status;} public RetryAttemptCount retryAttempts(){return retryAttempts;} public Instant lastRetryAt(){return lastRetryAt;} public Instant resolvedAt(){return resolvedAt;} public UUID resolvedBy(){return resolvedBy;} public String resolutionNote(){return resolutionNote;} public Instant createdAt(){return createdAt;}
}
