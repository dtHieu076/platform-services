package com.workflowplatform.core.shared.application.workflowengine.command;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowElementInstanceReference;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowInstanceReference;
import java.util.Objects;

public record ModifyWorkflowInstanceCommand(
        WorkflowInstanceReference instance,
        WorkflowElementInstanceReference elementToTerminate,
        String elementIdToActivate) {

    public ModifyWorkflowInstanceCommand {
        Objects.requireNonNull(instance, "instance");
        Objects.requireNonNull(elementToTerminate, "elementToTerminate");
        Objects.requireNonNull(elementIdToActivate, "elementIdToActivate");
        elementIdToActivate = elementIdToActivate.trim();
        if (elementIdToActivate.isEmpty()) {
            throw new IllegalArgumentException("elementIdToActivate must not be blank");
        }
    }
}
