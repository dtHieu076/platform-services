package com.workflowplatform.core.shared.domain.event;

import java.time.Instant;
import java.util.Objects;

/** Marker contract for immutable domain-event values. */
public interface DomainEvent {
    DomainEventMetadata metadata();

    default DomainEventId eventId() {
        return Objects.requireNonNull(metadata(), "eventMetadata").eventId();
    }

    default Instant occurredAt() {
        return Objects.requireNonNull(metadata(), "eventMetadata").occurredAt();
    }
}
