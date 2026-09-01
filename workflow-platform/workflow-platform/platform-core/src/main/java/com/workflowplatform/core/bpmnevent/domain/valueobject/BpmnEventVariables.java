package com.workflowplatform.core.bpmnevent.domain.valueobject;

import java.util.Map;

public record BpmnEventVariables(Map<String, Object> value) {
    public BpmnEventVariables {
        value = value == null ? Map.of() : Map.copyOf(value);
    }

    public static BpmnEventVariables of(Map<String, Object> value) {
        return new BpmnEventVariables(value);
    }
}
