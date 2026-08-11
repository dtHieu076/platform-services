package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** US-042 S4: declaredType BẮT BUỘC (kiểm kiểu phủ 100%). */
public record ParameterBindingRequest(
        @NotBlank @Size(max = 128) String jrxmlParamName,
        @Size(max = 500) String jsonPath,
        boolean required,
        @NotBlank @Size(max = 16) String declaredType
) {}
