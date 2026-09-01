package com.workflowplatform.core.usertask.domain.valueobject;

public record UserTaskPriority(Integer value) {
    public UserTaskPriority {
        if (value != null && (value < 0 || value > 100)) {
            throw new IllegalArgumentException("USER_TASK_PRIORITY_OUT_OF_RANGE");
        }
    }
    public static UserTaskPriority of(Integer value) { return new UserTaskPriority(value); }
}
