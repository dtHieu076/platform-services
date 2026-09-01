package com.workflowplatform.core.platform.workflowengine.zeebe.deployment;

import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import com.workflowplatform.core.shared.application.workflowengine.command.DeployWorkflowCommand;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowDefinitionReference;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowDeploymentReference;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowDeploymentPort;
import com.workflowplatform.core.shared.application.workflowengine.result.WorkflowDeploymentResult;
import io.camunda.zeebe.client.ZeebeClient;
import java.util.Objects;

public final class ZeebeWorkflowDeploymentAdapter implements WorkflowDeploymentPort {
    private final ZeebeClient client;
    private final ZeebeExceptionTranslator exceptions;

    public ZeebeWorkflowDeploymentAdapter(ZeebeClient client, ZeebeExceptionTranslator exceptions) {
        this.client = Objects.requireNonNull(client, "client");
        this.exceptions = Objects.requireNonNull(exceptions, "exceptions");
    }

    @Override
    public WorkflowDeploymentResult deploy(DeployWorkflowCommand command) {
        Objects.requireNonNull(command, "command");

        return exceptions.execute("deploy workflow", () -> {
            var resources = command.resources();
            var firstResource = resources.get(0);

            var deploy = client.newDeployResourceCommand()
                    .addResourceBytes(
                            firstResource.content(),
                            firstResource.name()
                    );

            for (int index = 1; index < resources.size(); index++) {
                var resource = resources.get(index);
                deploy = deploy.addResourceBytes(
                        resource.content(),
                        resource.name()
                );
            }

            var response = deploy.send().join();

            var workflows = response.getProcesses().stream()
                    .map(process -> new WorkflowDeploymentResult.DeployedWorkflow(
                            new WorkflowDefinitionReference(
                                    Long.toString(process.getProcessDefinitionKey())
                            ),
                            process.getBpmnProcessId(),
                            process.getVersion()
                    ))
                    .toList();

            return new WorkflowDeploymentResult(
                    new WorkflowDeploymentReference(Long.toString(response.getKey())),
                    workflows
            );
        });
    }
}