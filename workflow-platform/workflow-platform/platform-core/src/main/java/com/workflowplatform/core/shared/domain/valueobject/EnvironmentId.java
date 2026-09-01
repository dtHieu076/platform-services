package com.workflowplatform.core.shared.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record EnvironmentId(UUID value) {
    public EnvironmentId {
        Objects.requireNonNull(value, "environmentId");
    }

    public static EnvironmentId of(UUID value) {
        return new EnvironmentId(value);
    }
}
