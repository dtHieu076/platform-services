package com.workflowplatform.core.usertask.domain.valueobject;

public record UserTaskAction(String value) {
    public UserTaskAction {
        if (value != null) {
            value = value.trim();
            if (value.length() > 100) {
                throw new IllegalArgumentException("USER_TASK_ACTION_TOO_LONG");
            }
        }
    }
    public static UserTaskAction of(String value) { return value == null || value.isBlank() ? null : new UserTaskAction(value); }
}
