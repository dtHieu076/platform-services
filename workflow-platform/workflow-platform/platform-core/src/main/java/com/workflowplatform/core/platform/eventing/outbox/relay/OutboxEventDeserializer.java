package com.workflowplatform.core.platform.eventing.outbox.relay;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.shared.domain.event.DomainEvent;

import java.util.Objects;

/** Deserializes only DomainEvent classes from the application root package. */
public final class OutboxEventDeserializer {
    private static final String ALLOWED_PACKAGE_PREFIX = "com.workflowplatform.core.";
    private final ObjectMapper objectMapper;

    public OutboxEventDeserializer(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    public DomainEvent deserialize(String eventType, String payload) {
        String requiredType = requireText(eventType, "eventType");
        String requiredPayload = requireText(payload, "payload");
        if (!requiredType.startsWith(ALLOWED_PACKAGE_PREFIX)) {
            throw new IllegalArgumentException("Outbox event type is outside the allowed package");
        }
        try {
            Class<?> type = Class.forName(requiredType);
            if (!DomainEvent.class.isAssignableFrom(type)) {
                throw new IllegalArgumentException(requiredType + " is not a DomainEvent");
            }
            return (DomainEvent) objectMapper.readValue(requiredPayload, type);
        } catch (ReflectiveOperationException | java.io.IOException exception) {
            throw new IllegalStateException("Cannot deserialize outbox event " + requiredType, exception);
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}
