package com.workflowplatform.core.usertask.application.command;

import java.util.UUID;

public record UnclaimUserTaskCommand(String environment, UUID userTaskId, String reason) {
}
