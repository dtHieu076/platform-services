package com.reportplatform.core.reportdefinition.application.view;

public record ParameterBindingView(String jrxmlParamName, String jsonPath, boolean required,
                                   String declaredType, Integer deprecatedSinceVersion) {}
