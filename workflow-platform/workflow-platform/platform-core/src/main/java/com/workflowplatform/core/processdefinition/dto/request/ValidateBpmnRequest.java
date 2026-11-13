package com.workflowplatform.core.processdefinition.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record ValidateBpmnRequest(
    @NotBlank(message = "bpmnContent is required") String bpmnContent,
    String fileName,
    @Valid DeployProcessDefinitionRequest deployRequest) {}
