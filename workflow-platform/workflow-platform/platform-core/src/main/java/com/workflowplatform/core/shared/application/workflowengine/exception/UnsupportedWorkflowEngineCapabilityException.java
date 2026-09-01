package com.workflowplatform.core.shared.application.workflowengine.exception;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineCapability;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineId;
import java.util.Objects;

public final class UnsupportedWorkflowEngineCapabilityException extends WorkflowEngineException {
    private final WorkflowEngineCapability capability;

    public UnsupportedWorkflowEngineCapabilityException(
            WorkflowEngineId engineId,
            WorkflowEngineCapability capability) {
        super(engineId, "Workflow engine does not support capability: " +
                Objects.requireNonNull(capability, "capability"));
        this.capability = capability;
    }

    public WorkflowEngineCapability capability() {
        return capability;
    }
}
