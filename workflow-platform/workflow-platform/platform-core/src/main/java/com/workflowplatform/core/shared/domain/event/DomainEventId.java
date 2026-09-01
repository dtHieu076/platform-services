package com.workflowplatform.core.shared.domain.event;

import java.util.Objects;
import java.util.UUID;

public record DomainEventId(UUID value) {
    public DomainEventId {
        Objects.requireNonNull(value, "eventId");
    }

    public static DomainEventId of(UUID value) {
        return new DomainEventId(value);
    }

    public static DomainEventId newId() {
        return new DomainEventId(UUID.randomUUID());
    }
}
