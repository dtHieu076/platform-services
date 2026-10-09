package com.workflowplatform.core.processdefinition.infrastructure.workflowengine;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionDeploymentPort;
import com.workflowplatform.core.shared.application.workflowengine.command.DeployWorkflowCommand;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowResource;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowDeploymentPort;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class WorkflowEngineProcessDefinitionAdapter
    implements ProcessDefinitionDeploymentPort {

  private static final String DEFAULT_RESOURCE_NAME = "process.bpmn";

  private final WorkflowDeploymentPort workflowDeployment;

  @Override
  public DeploymentResult deploy(String bpmnContent, String resourceName) {
    Objects.requireNonNull(bpmnContent, "bpmnContent");
    String effectiveResourceName =
        resourceName == null || resourceName.isBlank()
            ? DEFAULT_RESOURCE_NAME
            : resourceName.trim();

    var engineResult =
        workflowDeployment.deploy(
            new DeployWorkflowCommand(
                List.of(
                    new WorkflowResource(
                        effectiveResourceName, bpmnContent.getBytes(StandardCharsets.UTF_8)))));

    var deployedWorkflow =
        engineResult.workflows().stream()
            .findFirst()
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Workflow engine deployment returned no deployed workflow"));

    return new DeploymentResult(
        positiveLong(engineResult.deployment().value(), "workflowDeploymentKey"),
        positiveLong(deployedWorkflow.definition().value(), "workflowProcessDefinitionKey"));
  }

  private Long positiveLong(String value, String field) {
    Objects.requireNonNull(value, field);
    final long parsed;
    try {
      parsed = Long.parseLong(value);
    } catch (NumberFormatException exception) {
      throw new IllegalStateException(
          field + " is not compatible with the current process-definition persistence model",
          exception);
    }
    if (parsed <= 0L) {
      throw new IllegalStateException(field + " must be positive");
    }
    return parsed;
  }
}
