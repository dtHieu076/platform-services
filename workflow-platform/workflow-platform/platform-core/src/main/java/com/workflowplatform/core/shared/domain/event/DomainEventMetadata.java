package com.workflowplatform.core.shared.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** Immutable metadata carried by every domain event. */
public record DomainEventMetadata(
        DomainEventId eventId,
        Instant occurredAt,
        String sourceModule,
        String correlationId,
        Map<String, Object> attributes) {

    public DomainEventMetadata {
        eventId = eventId == null ? DomainEventId.newId() : eventId;
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
        sourceModule = requireText(sourceModule, "sourceModule");
        correlationId = normalizeNullable(correlationId);
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    public static DomainEventMetadata of(Instant occurredAt, String sourceModule) {
        return new DomainEventMetadata(DomainEventId.newId(), occurredAt, sourceModule, null, Map.of());
    }

    public static DomainEventMetadata correlated(
            Instant occurredAt,
            String sourceModule,
            String correlationId) {
        return new DomainEventMetadata(
                DomainEventId.newId(), occurredAt, sourceModule, correlationId, Map.of());
    }

    public DomainEventMetadata withCorrelationId(String value) {
        return new DomainEventMetadata(eventId, occurredAt, sourceModule, value, attributes);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    private static String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
