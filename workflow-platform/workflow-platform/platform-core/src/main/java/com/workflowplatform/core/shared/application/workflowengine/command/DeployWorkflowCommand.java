package com.workflowplatform.core.shared.application.workflowengine.command;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowResource;
import java.util.List;

public record DeployWorkflowCommand(List<WorkflowResource> resources) {
    public DeployWorkflowCommand {
        resources = resources == null ? List.of() : List.copyOf(resources);
        if (resources.isEmpty()) {
            throw new IllegalArgumentException("resources must not be empty");
        }
    }
}
