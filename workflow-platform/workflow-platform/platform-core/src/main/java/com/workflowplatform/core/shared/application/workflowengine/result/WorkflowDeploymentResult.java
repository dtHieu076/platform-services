package com.workflowplatform.core.shared.application.workflowengine.result;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowDefinitionReference;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowDeploymentReference;
import java.util.List;
import java.util.Objects;

public record WorkflowDeploymentResult(
        WorkflowDeploymentReference deployment,
        List<DeployedWorkflow> workflows) {

    public WorkflowDeploymentResult {
        Objects.requireNonNull(deployment, "deployment");
        workflows = workflows == null ? List.of() : List.copyOf(workflows);
    }

    public record DeployedWorkflow(
            WorkflowDefinitionReference definition,
            String processId,
            int version) {

        public DeployedWorkflow {
            Objects.requireNonNull(definition, "definition");
            Objects.requireNonNull(processId, "processId");
            processId = processId.trim();
            if (processId.isEmpty()) {
                throw new IllegalArgumentException("processId must not be blank");
            }
            if (version <= 0) {
                throw new IllegalArgumentException("version must be positive");
            }
        }
    }
}
