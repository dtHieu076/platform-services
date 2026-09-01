package com.workflowplatform.core.usertask.domain.valueobject;

public record FormKey(String value) {
    public FormKey {
        if (value != null) {
            value = value.trim();
            if (value.length() > 500) {
                throw new IllegalArgumentException("FORM_KEY_TOO_LONG");
            }
        }
    }
    public static FormKey of(String value) { return value == null || value.isBlank() ? null : new FormKey(value); }
}
