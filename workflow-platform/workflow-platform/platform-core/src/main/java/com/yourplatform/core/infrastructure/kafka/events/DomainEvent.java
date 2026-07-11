package com.yourplatform.core.infrastructure.kafka.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Base type for every internal domain event published for webhook/alert
 * fan-out.
 */
public abstract class DomainEvent {

    private final String eventType;
    private final UUID environmentId;
    private final Instant occurredAt;

    protected DomainEvent(String eventType, UUID environmentId) {
        this.eventType = eventType;
        this.environmentId = environmentId;
        this.occurredAt = Instant.now();
    }

    public String getEventType() {
        return eventType;
    }

    public UUID getEnvironmentId() {
        return environmentId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
