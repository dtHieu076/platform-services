package com.workflowplatform.core.shared.port;

import com.workflowplatform.core.shared.event.DomainEvent;
import java.util.List;
import java.util.Objects;

/** Boundary for appending domain events to a transactional outbox. */
public interface OutboxPort {

  void append(DomainEvent event);

  default void appendAll(List<? extends DomainEvent> events) {
    Objects.requireNonNull(events, "events")
        .forEach(event -> append(Objects.requireNonNull(event, "event")));
  }
}
