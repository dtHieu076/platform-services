package com.reportplatform.core.reportdefinition.application.command;

/** declaredType nullable — khai kiểu để cross-check US-042 S4 (null => bỏ qua check kiểu). */
public record ParameterBindingInput(String jrxmlParamName, String jsonPath, boolean required,
                                    String declaredType) {}
