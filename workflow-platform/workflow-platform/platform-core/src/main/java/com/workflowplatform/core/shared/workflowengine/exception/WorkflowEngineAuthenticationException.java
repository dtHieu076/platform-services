package com.workflowplatform.core.shared.workflowengine.exception;

import com.workflowplatform.core.shared.workflowengine.model.WorkflowEngineId;

public final class WorkflowEngineAuthenticationException extends WorkflowEngineException {
    public WorkflowEngineAuthenticationException(WorkflowEngineId engineId, String message, Throwable cause) {
        super(engineId, message, cause);
    }
}
