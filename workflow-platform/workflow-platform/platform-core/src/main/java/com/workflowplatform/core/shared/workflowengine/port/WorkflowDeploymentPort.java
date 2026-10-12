package com.workflowplatform.core.shared.workflowengine.port;

import com.workflowplatform.core.shared.workflowengine.command.DeployWorkflowCommand;
import com.workflowplatform.core.shared.workflowengine.result.WorkflowDeploymentResult;

public interface WorkflowDeploymentPort {
    WorkflowDeploymentResult deploy(DeployWorkflowCommand command);
}
