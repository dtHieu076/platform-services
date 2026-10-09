package com.workflowplatform.core.usertask.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.domain.model.UserTask;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class UserTaskAuditAdapter implements UserTaskAuditPort {
  private final AuditLogWriter writer;

  @Override
  public void recordAssigned(UUID environmentId, UserTask before, UserTask after, String reason) {
    write(environmentId, "user-task.assigned", before, after, reason);
  }

  @Override
  public void recordClaimed(UUID environmentId, UserTask before, UserTask after, String reason) {
    write(environmentId, "user-task.claimed", before, after, reason);
  }

  @Override
  public void recordUnclaimed(UUID environmentId, UserTask before, UserTask after, String reason) {
    write(environmentId, "user-task.unclaimed", before, after, reason);
  }

  @Override
  public void recordCompleted(UUID environmentId, UserTask before, UserTask after, String reason) {
    write(environmentId, "user-task.completed", before, after, reason);
  }

  @Override
  public void recordSynced(UUID environmentId, UserTask after) {
    writer.write(
        AppendAuditLogCommand.forCurrentActorAction(
            environmentId,
            "user-task.synced",
            "user-task",
            String.valueOf(after.id().value()),
            after.bpmnElementId(),
            null,
            snapshot(after),
            null));
  }

  private void write(
      UUID environmentId, String action, UserTask before, UserTask after, String reason) {
    writer.write(
        AppendAuditLogCommand.forCurrentActorAction(
            environmentId,
            action,
            "user-task",
            String.valueOf(after.id().value()),
            after.bpmnElementId(),
            snapshot(before),
            snapshot(after),
            reason));
  }

  private Map<String, Object> snapshot(UserTask task) {
    if (task == null) {
      return null;
    }
    var map = new LinkedHashMap<String, Object>();
    map.put("id", task.id().value());
    map.put(
        "zeebeUserTaskKey",
        task.zeebeUserTaskKey() == null ? null : task.zeebeUserTaskKey().value());
    map.put(
        "processInstanceId",
        task.processInstanceId() == null ? null : task.processInstanceId().value());
    map.put("bpmnElementId", task.bpmnElementId());
    map.put("state", task.state() == null ? null : task.state().value());
    map.put("assignee", task.assignee() == null ? null : task.assignee().value());
    map.put("claimedAt", task.claimedAt());
    map.put("completedAt", task.completedAt());
    return map;
  }
}
