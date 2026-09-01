package com.workflowplatform.core.shared.application.workflowengine.exception;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineId;

public abstract class WorkflowEngineException extends RuntimeException {
    private final WorkflowEngineId engineId;

    protected WorkflowEngineException(WorkflowEngineId engineId, String message) {
        super(message);
        this.engineId = engineId;
    }

    protected WorkflowEngineException(WorkflowEngineId engineId, String message, Throwable cause) {
        super(message, cause);
        this.engineId = engineId;
    }

    public WorkflowEngineId engineId() {
        return engineId;
    }
}
