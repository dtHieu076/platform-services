package com.workflowplatform.core.shared.application.workflowengine.port;

import com.workflowplatform.core.shared.application.workflowengine.command.DeployWorkflowCommand;
import com.workflowplatform.core.shared.application.workflowengine.result.WorkflowDeploymentResult;

public interface WorkflowDeploymentPort {
    WorkflowDeploymentResult deploy(DeployWorkflowCommand command);
}
