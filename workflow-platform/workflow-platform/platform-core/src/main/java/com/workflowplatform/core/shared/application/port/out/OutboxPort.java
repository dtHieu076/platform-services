package com.workflowplatform.core.shared.application.port.out;

import java.util.List;
import java.util.Objects;

import com.workflowplatform.core.shared.domain.event.DomainEvent;

/** Boundary for appending domain events to a transactional outbox. */
public interface OutboxPort {
    void append(DomainEvent event);

    default void appendAll(List<? extends DomainEvent> events) {
        Objects.requireNonNull(events, "events").forEach(event -> append(Objects.requireNonNull(event, "event")));
    }
}
