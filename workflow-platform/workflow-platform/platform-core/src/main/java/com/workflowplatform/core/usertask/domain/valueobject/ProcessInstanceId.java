package com.workflowplatform.core.usertask.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record ProcessInstanceId(UUID value) {
    public ProcessInstanceId {
        Objects.requireNonNull(value, "processInstanceId");
    }
    public static ProcessInstanceId of(UUID value) { return new ProcessInstanceId(value); }
}
