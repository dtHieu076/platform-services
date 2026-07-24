package com.workflowplatform.core.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Lớp trừu tượng cơ sở đại diện cho tất cả các sự kiện nghiệp vụ (Domain Event)
 * phát sinh trong hệ thống.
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
