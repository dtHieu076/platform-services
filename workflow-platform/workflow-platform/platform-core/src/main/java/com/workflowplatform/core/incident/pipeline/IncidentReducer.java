package com.workflowplatform.core.incident.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.processinstance.pipeline.ProcessInstanceState;
import java.time.Instant;
import org.rocksdb.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Reducer cho INCIDENT. */
@Component
public class IncidentReducer implements Reducer {

  private static final Logger LOG = LoggerFactory.getLogger(IncidentReducer.class);

  @Override
  public String valueType() {
    return "INCIDENT";
  }

  @Override
  public void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    long key = record.key() == null ? 0L : record.key();
    if (key <= 0L) return;

    String intent = record.intent() == null ? "" : record.intent();
    long pos = record.position() == null ? 0L : record.position();
    Instant at = record.timestamp() == null ? Instant.now() : record.timestamp();

    IncidentState current = store.get(KeySpace.INCIDENT, key, IncidentState.class).orElse(null);
    if (current != null && current.lastPosition() >= pos) {
      LOG.trace("incident_reducer_skip_stale key={}", key);
      return;
    }

    long piKey = v.path("processInstanceKey").asLong();
    ProcessInstanceState pi = null;
    if (piKey > 0L) {
      pi = store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class).orElse(null);
    }
    if (current == null && pi == null) {
      LOG.debug("incident_reducer_pi_missing key={} piKey={}", key, piKey);
      throw new IllegalStateException("INCIDENT_REQUIRES_PI_STATE key=" + key + " piKey=" + piKey);
    }

    IncidentState base =
        current != null ? current : IncidentState.initial(key, pi.environmentId(), at, pos);

    String status = "RESOLVED".equals(intent) ? "resolved" : "open";
    Instant resolvedAt = "RESOLVED".equals(intent) ? at : base.resolvedAt();

    IncidentState next =
        new IncidentState(
            key,
            status,
            v.path("errorType").asText(base.incidentType()),
            v.path("errorMessage").asText(base.incidentMessage()),
            piKey > 0L ? piKey : base.processInstanceKey(),
            pi != null ? pi.id() : base.processInstanceId(),
            pi != null ? pi.processDefinitionId() : base.processDefinitionId(),
            v.path("jobKey").isMissingNode() ? base.zeebeJobKey() : v.path("jobKey").asLong(),
            v.path("elementInstanceKey").isMissingNode()
                ? base.elementInstanceKey()
                : v.path("elementInstanceKey").asLong(),
            v.path("elementId").asText(base.elementId()),
            base.topicId(),
            base.environmentId(),
            base.createdAt(),
            resolvedAt,
            pos);

    store.put(KeySpace.INCIDENT, key, next, batch);
  }
}
