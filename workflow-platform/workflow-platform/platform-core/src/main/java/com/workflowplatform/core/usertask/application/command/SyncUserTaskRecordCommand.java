package com.workflowplatform.core.usertask.application.command;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record SyncUserTaskRecordCommand(
    String environment,
    UUID id,
    Long zeebeUserTaskKey,
    UUID processInstanceId,
    Long elementInstanceKey,
    String bpmnElementId,
    String bpmnProcessId,
    String state,
    String assignee,
    List<String> candidateGroups,
    List<String> candidateUsers,
    Map<String, Object> variables,
    String formKey,
    Integer priority,
    Instant dueDate,
    Instant followUpDate,
    Instant claimedAt,
    Instant completedAt,
    Instant createdAt) {

    public SyncUserTaskRecordCommand {
        candidateGroups = candidateGroups == null ? List.of() : List.copyOf(candidateGroups);
        candidateUsers = candidateUsers == null ? List.of() : List.copyOf(candidateUsers);
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
