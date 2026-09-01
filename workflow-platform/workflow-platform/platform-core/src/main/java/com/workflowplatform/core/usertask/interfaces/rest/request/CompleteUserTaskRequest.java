package com.workflowplatform.core.usertask.interfaces.rest.request;

import java.util.Map;

public record CompleteUserTaskRequest(Map<String, Object> variables, String action, String reason) {
}
