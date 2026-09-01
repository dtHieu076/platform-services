package com.workflowplatform.core.jobgateway.domain.valueobject;

import java.util.Objects;

public record BpmnErrorCode(String value) {
    public BpmnErrorCode {
        Objects.requireNonNull(value, "bpmnErrorCode");
        value = value.trim();
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("invalid bpmn error code");
        }
    }

    public static BpmnErrorCode of(String value) {
        return new BpmnErrorCode(value);
    }
}
