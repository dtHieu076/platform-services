package com.workflowplatform.core.usertask.application.query;

import java.util.UUID;

public record GetUserTaskByIdQuery(String environment, UUID userTaskId) {
}
