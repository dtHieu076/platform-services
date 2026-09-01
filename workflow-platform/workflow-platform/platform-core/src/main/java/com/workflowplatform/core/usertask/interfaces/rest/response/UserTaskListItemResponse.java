package com.workflowplatform.core.usertask.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserTaskListItemResponse(UUID id, Long zeebeUserTaskKey, UUID processInstanceId, Long elementInstanceKey,
    String bpmnElementId, String bpmnProcessId, String state, String assignee, List<String> candidateGroups,
    List<String> candidateUsers, String formKey, Integer priority, Instant dueDate, Instant followUpDate,
    Instant claimedAt, Instant completedAt, Instant createdAt) {
}
