package com.workflowplatform.core.shared.application.workflowengine.result;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowDefinitionReference;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowInstanceReference;
import java.util.Objects;

public record WorkflowStartResult(
        WorkflowInstanceReference instance,
        WorkflowDefinitionReference definition) {

    public WorkflowStartResult {
        Objects.requireNonNull(instance, "instance");
    }
}
