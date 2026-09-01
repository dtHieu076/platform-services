package com.workflowplatform.core.shared.application.workflowengine.exception;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineId;

public final class WorkflowEngineAuthenticationException extends WorkflowEngineException {
    public WorkflowEngineAuthenticationException(WorkflowEngineId engineId, String message, Throwable cause) {
        super(engineId, message, cause);
    }
}
