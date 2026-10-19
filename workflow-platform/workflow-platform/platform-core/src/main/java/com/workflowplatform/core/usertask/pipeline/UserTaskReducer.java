package com.workflowplatform.core.usertask.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.processinstance.pipeline.ProcessInstanceState;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.rocksdb.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserTaskReducer implements Reducer {

  private static final Logger LOG = LoggerFactory.getLogger(UserTaskReducer.class);

  @Override
  public String valueType() {
    return "USER_TASK";
  }

  @Override
  public void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    long taskKey = v.path("userTaskKey").asLong();
    long piKey = v.path("processInstanceKey").asLong();
    if (taskKey <= 0L || piKey <= 0L) return;

    ProcessInstanceState pi =
        store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class).orElse(null);
    if (pi == null) {
      throw new IllegalStateException(
          "USER_TASK_REQUIRES_PI_STATE taskKey="
              + taskKey
              + " piKey="
              + piKey
              + " — record USER_TASK phải được reduce sau PROCESS_INSTANCE");
    }

    String intent = record.intent() == null ? "" : record.intent();
    long pos = record.position() == null ? 0L : record.position();
    Instant at = record.timestamp() == null ? Instant.now() : record.timestamp();

    Optional<UserTaskState> cur = store.get(KeySpace.USER_TASK, taskKey, UserTaskState.class);

    UserTaskState next;
    if (cur.isEmpty()) {
      next = UserTaskState.initial(taskKey, pi.environmentId(), pi.id(), piKey, pos);
    } else {
      next = cur.get();
    }

    String state = mapState(intent);
    Instant claimedAt =
        ("ASSIGNED".equals(intent) || "CLAIMED".equals(intent)) ? at : next.claimedAt();
    Instant completedAt = "COMPLETED".equals(intent) ? at : next.completedAt();

    UserTaskState updated =
        new UserTaskState(
            next.zeebeUserTaskKey(),
            next.id(),
            next.environmentId(),
            next.processInstanceId(),
            next.processInstanceKey(),
            v.path("elementInstanceKey").isMissingNode()
                ? next.elementInstanceKey()
                : v.path("elementInstanceKey").asLong(),
            v.path("elementId").asText(next.elementId()),
            v.path("bpmnProcessId").asText(next.bpmnProcessId()),
            state,
            v.path("assignee").asText(next.assignee()),
            v.path("formKey").asText(next.formKey()),
            v.path("priority").isMissingNode() ? next.priority() : v.path("priority").asInt(),
            next.createdAt() != null ? next.createdAt() : at,
            claimedAt,
            completedAt,
            pos);

    if (cur.isEmpty() || !updated.equals(cur.get())) {
      store.put(KeySpace.USER_TASK, taskKey, updated, batch);
    }
  }

  private static String mapState(String intent) {
    return switch (intent) {
      case "CREATED", "UPDATED" -> "created";
      case "ASSIGNED", "CLAIMED" -> "claimed";
      case "COMPLETED" -> "completed";
      case "CANCELED" -> "canceled";
      default -> "created";
    };
  }
}
