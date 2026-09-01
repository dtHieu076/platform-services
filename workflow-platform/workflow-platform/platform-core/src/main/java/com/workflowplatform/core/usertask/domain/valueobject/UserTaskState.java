package com.workflowplatform.core.usertask.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record UserTaskState(String value) {
    private static final Set<String> ALLOWED = Set.of("created", "assigned", "completed", "canceled", "failed");

    public UserTaskState {
        if (value == null || value.isBlank()) {
            value = "created";
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(value)) {
            throw new IllegalArgumentException("USER_TASK_STATE_UNKNOWN");
        }
    }
    public static UserTaskState of(String value) { return new UserTaskState(value); }
    public boolean completed() { return "completed".equals(value); }
}
