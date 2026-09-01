package com.workflowplatform.core.shared.application.workflowengine.exception;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineId;

public final class WorkflowEngineUnavailableException extends WorkflowEngineException {
    public WorkflowEngineUnavailableException(WorkflowEngineId engineId, String message, Throwable cause) {
        super(engineId, message, cause);
    }
}
