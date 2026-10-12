package com.workflowplatform.core.shared.workflowengine.result;

import com.workflowplatform.core.shared.workflowengine.model.WorkflowDefinitionReference;
import com.workflowplatform.core.shared.workflowengine.model.WorkflowInstanceReference;
import java.util.Objects;

public record WorkflowStartResult(
        WorkflowInstanceReference instance,
        WorkflowDefinitionReference definition) {

    public WorkflowStartResult {
        Objects.requireNonNull(instance, "instance");
    }
}
