package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject;

public record ZeebeIntent(String value) {
    public ZeebeIntent {
        value = value == null ? "" : value.trim();
    }
}
