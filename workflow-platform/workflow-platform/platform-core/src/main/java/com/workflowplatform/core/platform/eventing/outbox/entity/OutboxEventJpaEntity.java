package com.workflowplatform.core.platform.eventing.outbox.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "domain_event_outbox")
public class OutboxEventJpaEntity {
    @Id
    private UUID eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String sourceModule;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(columnDefinition = "text")
    private String lastError;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant publishedAt;

    protected OutboxEventJpaEntity() {
    }

    public OutboxEventJpaEntity(
            UUID eventId,
            String eventType,
            String sourceModule,
            Instant occurredAt,
            String payload,
            Instant createdAt) {
        this.eventId = Objects.requireNonNull(eventId, "eventId");
        this.eventType = requireText(eventType, "eventType");
        this.sourceModule = requireText(sourceModule, "sourceModule");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
        this.payload = requireText(payload, "payload");
        this.status = OutboxStatus.PENDING;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public void markPublished(Instant at) {
        status = OutboxStatus.PUBLISHED;
        publishedAt = Objects.requireNonNull(at, "publishedAt");
        lastError = null;
    }

    public void markFailed(String error, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        attempts++;
        lastError = truncate(error, 4000);
        status = attempts >= maxAttempts ? OutboxStatus.DEAD_LETTER : OutboxStatus.PENDING;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }

    private static String truncate(String value, int maxLength) {
        String safe = value == null || value.isBlank() ? "Unknown outbox delivery failure" : value;
        return safe.substring(0, Math.min(safe.length(), maxLength));
    }
}
