package com.workflowplatform.core.shared.application.workflowengine.command;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowElementInstanceReference;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowInstanceReference;
import java.util.Map;
import java.util.Objects;

public record SetWorkflowVariablesCommand(
        WorkflowInstanceReference instance,
        WorkflowElementInstanceReference scope,
        Map<String, Object> variables) {

    public SetWorkflowVariablesCommand {
        Objects.requireNonNull(instance, "instance");
        variables = variables == null ? Map.of() : Map.copyOf(variables);
        if (variables.isEmpty()) {
            throw new IllegalArgumentException("variables must not be empty");
        }
    }
}
