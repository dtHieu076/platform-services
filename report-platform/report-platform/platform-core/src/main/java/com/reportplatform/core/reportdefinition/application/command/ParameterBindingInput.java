package com.reportplatform.core.reportdefinition.application.command;

public record ParameterBindingInput(String jrxmlParamName, String jsonPath, boolean required) {}
