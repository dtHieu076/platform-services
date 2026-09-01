package com.workflowplatform.core.usertask.application.query;

import java.time.Instant;
import java.util.UUID;

public record ListUserTasksQuery(
    String environment,
    int page,
    int pageSize,
    String state,
    String assignee,
    UUID processInstanceId,
    String bpmnProcessId,
    String bpmnElementId,
    Instant dueBefore,
    String sortBy,
    String sortDir) {
}
