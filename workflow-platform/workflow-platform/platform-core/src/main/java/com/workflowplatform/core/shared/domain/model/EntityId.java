package com.workflowplatform.core.shared.domain.model;

import java.util.Objects;
import java.util.UUID;

public record EntityId(UUID value) {
    public EntityId {
        Objects.requireNonNull(value, "id");
    }

    public static EntityId of(UUID value) {
        return new EntityId(value);
    }

    public static EntityId newId() {
        return new EntityId(UUID.randomUUID());
    }
}
