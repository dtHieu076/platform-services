package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Map;

public record ProcessInstanceVariableValue(Map<String, Object> value) {
    public static ProcessInstanceVariableValue of(Map<String, Object> value) { return new ProcessInstanceVariableValue(value == null ? Map.of() : Map.copyOf(value)); }
}
