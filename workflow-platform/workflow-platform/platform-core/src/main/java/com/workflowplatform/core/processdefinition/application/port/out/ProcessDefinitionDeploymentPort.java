package com.workflowplatform.core.processdefinition.application.port.out;

/**
 * Technology-neutral boundary used by the process-definition feature
 * to deploy a process definition to the configured workflow engine.
 */
public interface ProcessDefinitionDeploymentPort {

    DeploymentResult deploy(
            String bpmnContent,
            String resourceName
    );

    record DeploymentResult(
            Long workflowDeploymentKey,
            Long workflowProcessDefinitionKey
    ) {
        public DeploymentResult {
            if (workflowDeploymentKey == null
                    || workflowDeploymentKey <= 0) {
                throw new IllegalArgumentException(
                        "workflowDeploymentKey must be positive"
                );
            }

            if (workflowProcessDefinitionKey == null
                    || workflowProcessDefinitionKey <= 0) {
                throw new IllegalArgumentException(
                        "workflowProcessDefinitionKey must be positive"
                );
            }
        }
    }
}
