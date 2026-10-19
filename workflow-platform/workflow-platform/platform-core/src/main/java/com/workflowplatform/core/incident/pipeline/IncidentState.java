package com.workflowplatform.core.incident.pipeline;

import java.time.Instant;
import java.util.UUID;

/** State bất biến của một INCIDENT trong RocksDB. */
public record IncidentState(
    long zeebeIncidentKey,
    String status,
    String incidentType,
    String incidentMessage,
    Long processInstanceKey,
    UUID processInstanceId,
    UUID processDefinitionId,
    Long zeebeJobKey,
    Long elementInstanceKey,
    String elementId,
    UUID topicId,
    UUID environmentId,
    Instant createdAt,
    Instant resolvedAt,
    long lastPosition) {

  public static IncidentState initial(long key, UUID envId, Instant at, long pos) {
    return new IncidentState(
        key, "open", null, null, null, null, null, null, null, null, null, envId, at, null, pos);
  }

  public IncidentState withStatus(String newStatus, Instant resolvedAt, long pos) {
    return new IncidentState(
        zeebeIncidentKey,
        newStatus,
        incidentType,
        incidentMessage,
        processInstanceKey,
        processInstanceId,
        processDefinitionId,
        zeebeJobKey,
        elementInstanceKey,
        elementId,
        topicId,
        environmentId,
        createdAt,
        resolvedAt,
        pos);
  }
}
