package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ParameterBindingResponse(String jrxmlParamName, String jsonPath, boolean required,
                                       String declaredType, Integer deprecatedSinceVersion) {}
