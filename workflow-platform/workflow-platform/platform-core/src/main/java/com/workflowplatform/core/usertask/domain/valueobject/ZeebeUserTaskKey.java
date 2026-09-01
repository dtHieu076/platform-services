package com.workflowplatform.core.usertask.domain.valueobject;

public record ZeebeUserTaskKey(Long value) {
    public ZeebeUserTaskKey {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("ZEEBE_USER_TASK_KEY_NEGATIVE");
        }
    }
    public static ZeebeUserTaskKey of(Long value) { return new ZeebeUserTaskKey(value); }
}
