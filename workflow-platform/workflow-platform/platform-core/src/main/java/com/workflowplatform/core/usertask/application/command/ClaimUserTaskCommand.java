package com.workflowplatform.core.usertask.application.command;

import java.util.UUID;

public record ClaimUserTaskCommand(String environment, UUID userTaskId, String reason) {
}
