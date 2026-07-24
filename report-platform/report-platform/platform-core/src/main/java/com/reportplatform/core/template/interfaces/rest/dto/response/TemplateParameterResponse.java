package com.reportplatform.core.template.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.template.domain.model.ParameterType;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateParameterResponse(
        String name, ParameterType type, String description,
        boolean required, String defaultValueExpr
) {}
