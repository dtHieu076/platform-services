package com.workflowplatform.core.usertask.interfaces.rest.request;

import java.time.Instant;
import java.util.UUID;

public record ListUserTasksRequest(int page, int pageSize, String state, String assignee, UUID processInstanceId,
    String bpmnProcessId, String bpmnElementId, Instant dueBefore, String sortBy, String sortDir) {
}
