package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record ServiceId(UUID value) {
    public ServiceId {
        Objects.requireNonNull(value, "serviceId");
    }

    public static ServiceId of(UUID value) {
        return new ServiceId(value);
    }
}
