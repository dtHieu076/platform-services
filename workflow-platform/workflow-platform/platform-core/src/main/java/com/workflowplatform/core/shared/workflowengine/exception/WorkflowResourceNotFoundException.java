package com.workflowplatform.core.shared.workflowengine.exception;

import com.workflowplatform.core.shared.workflowengine.model.WorkflowEngineId;

public final class WorkflowResourceNotFoundException extends WorkflowEngineException {
    public WorkflowResourceNotFoundException(WorkflowEngineId engineId, String message, Throwable cause) {
        super(engineId, message, cause);
    }
}
