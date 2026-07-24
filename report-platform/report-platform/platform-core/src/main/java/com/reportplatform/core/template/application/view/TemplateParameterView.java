package com.reportplatform.core.template.application.view;

import com.reportplatform.core.template.domain.model.ParameterType;

public record TemplateParameterView(
        String name, ParameterType type, String description,
        boolean required, String defaultValueExpr
) {}
