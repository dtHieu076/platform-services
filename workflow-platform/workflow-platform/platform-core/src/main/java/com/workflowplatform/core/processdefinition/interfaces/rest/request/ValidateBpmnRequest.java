package com.workflowplatform.core.processdefinition.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;

public record ValidateBpmnRequest(
        @NotBlank(message = "bpmnContent is required")
        String bpmnContent,
        String fileName
) {}