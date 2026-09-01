package com.workflowplatform.core.usertask.domain.valueobject;

public record ElementInstanceKey(Long value) {
    public ElementInstanceKey {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("ELEMENT_INSTANCE_KEY_NEGATIVE");
        }
    }
    public static ElementInstanceKey of(Long value) { return new ElementInstanceKey(value); }
}
