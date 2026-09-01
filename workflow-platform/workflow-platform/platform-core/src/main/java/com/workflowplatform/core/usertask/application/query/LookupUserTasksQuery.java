package com.workflowplatform.core.usertask.application.query;

import java.util.UUID;

public record LookupUserTasksQuery(String environment, UUID processInstanceId, String assignee, String state, int limit) {
}
