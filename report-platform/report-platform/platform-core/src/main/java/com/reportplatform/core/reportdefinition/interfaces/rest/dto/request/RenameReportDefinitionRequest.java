package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameReportDefinitionRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description
) {}
