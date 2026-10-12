package com.workflowplatform.core.usertask.dto.response;

import java.util.UUID;

public record UserTaskLookupResponse(
    UUID id,
    Long zeebeUserTaskKey,
    UUID processInstanceId,
    String bpmnElementId,
    String state,
    String assignee) {}
