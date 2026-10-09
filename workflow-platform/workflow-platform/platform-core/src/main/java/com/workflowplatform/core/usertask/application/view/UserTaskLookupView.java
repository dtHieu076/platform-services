package com.workflowplatform.core.usertask.application.view;

import java.util.UUID;

public record UserTaskLookupView(
    UUID id,
    Long zeebeUserTaskKey,
    UUID processInstanceId,
    String bpmnElementId,
    String state,
    String assignee) {}
