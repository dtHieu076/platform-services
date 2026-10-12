package com.workflowplatform.core.shared.workflowengine.exception;

import com.workflowplatform.core.shared.workflowengine.model.WorkflowEngineId;

public final class WorkflowCommandTimeoutException extends WorkflowEngineException {
    public WorkflowCommandTimeoutException(WorkflowEngineId engineId, String message, Throwable cause) {
        super(engineId, message, cause);
    }
}
