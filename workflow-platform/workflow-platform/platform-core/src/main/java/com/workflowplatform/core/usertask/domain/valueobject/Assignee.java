package com.workflowplatform.core.usertask.domain.valueobject;

public record Assignee(String value) {
    public Assignee {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("ASSIGNEE_TOO_LONG");
            }
        }
    }
    public static Assignee of(String value) { return value == null || value.isBlank() ? null : new Assignee(value); }
}
