package com.workflowplatform.core.job.domain.valueobject;

import java.util.UUID;

public record ServiceId(UUID value) {
    public static ServiceId of(UUID value) {
        return new ServiceId(value);
    }
}
