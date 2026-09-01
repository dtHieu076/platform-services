package com.workflowplatform.core.job.domain.valueobject;

import java.util.UUID;

public record ProcessInstanceId(UUID value) {
    public static ProcessInstanceId of(UUID value) {
        return new ProcessInstanceId(value);
    }
}
