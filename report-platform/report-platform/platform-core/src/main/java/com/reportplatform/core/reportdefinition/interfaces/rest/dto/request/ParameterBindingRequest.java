package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParameterBindingRequest(
        @NotBlank @Size(max = 128) String jrxmlParamName,
        @Size(max = 500) String jsonPath,
        boolean required
) {}
