package com.workflowplatform.core.usertask.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import com.workflowplatform.core.usertask.integration.UserTaskAuditPort;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserTaskAuditAdapter implements UserTaskAuditPort {

  private static final String RESOURCE_TYPE = "user-task";

  private final AuditLogWriter writer;

  @Override
  public void recordAssigned(UUID environmentId, UserTaskEntity task, String reason) {
    write(environmentId, "user-task.assigned", task, reason);
  }

  @Override
  public void recordClaimed(UUID environmentId, UserTaskEntity task, String reason) {
    write(environmentId, "user-task.claimed", task, reason);
  }

  @Override
  public void recordUnclaimed(UUID environmentId, UserTaskEntity task, String reason) {
    write(environmentId, "user-task.unclaimed", task, reason);
  }

  @Override
  public void recordCompleted(UUID environmentId, UserTaskEntity task, String reason) {
    write(environmentId, "user-task.completed", task, reason);
  }

  @Override
  public void recordSynced(UUID environmentId, UserTaskEntity task) {
    writer.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "user-task.synced",
            RESOURCE_TYPE,
            task.getId().toString(),
            task.getBpmnElementId(),
            null,
            snapshot(task),
            null));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private void write(UUID environmentId, String action, UserTaskEntity task, String reason) {
    writer.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            action,
            RESOURCE_TYPE,
            task.getId().toString(),
            task.getBpmnElementId(),
            null,
            snapshot(task),
            reason));
  }

  private Map<String, Object> snapshot(UserTaskEntity task) {
    if (task == null) {
      return null;
    }
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", task.getId());
    map.put("zeebeUserTaskKey", task.getZeebeUserTaskKey());
    map.put("processInstanceId", task.getProcessInstanceId());
    map.put("bpmnElementId", task.getBpmnElementId());
    map.put("state", task.getState());
    map.put("assignee", task.getAssignee());
    map.put("claimedAt", task.getClaimedAt());
    map.put("completedAt", task.getCompletedAt());
    return map;
  }
}
