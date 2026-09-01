package com.workflowplatform.core.usertask.application.command;

import java.util.UUID;

public record AssignUserTaskCommand(String environment, UUID userTaskId, String assignee, String reason) {
}
