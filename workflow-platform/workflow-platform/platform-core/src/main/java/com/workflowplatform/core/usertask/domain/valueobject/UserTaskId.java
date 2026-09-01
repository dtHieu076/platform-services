package com.workflowplatform.core.usertask.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record UserTaskId(UUID value) {
    public UserTaskId {
        Objects.requireNonNull(value, "userTaskId");
    }
    public static UserTaskId of(UUID value) { return new UserTaskId(value); }
}
