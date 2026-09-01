package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject;

public record ZeebeValueType(String value) {
    public ZeebeValueType {
        value = value == null ? "" : value.trim();
    }
    public boolean is(String expected) {
        return expected != null && value.equals(expected);
    }
}
