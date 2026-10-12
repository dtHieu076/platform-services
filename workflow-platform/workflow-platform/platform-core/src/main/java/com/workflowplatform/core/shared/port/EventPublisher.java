package com.workflowplatform.core.shared.port;

import com.workflowplatform.core.shared.event.DomainEvent;
import java.util.List;
import java.util.Objects;

/** Technology-neutral publisher for domain events after they are ready for delivery. */
public interface EventPublisher {

  void publish(DomainEvent event);

  default void publishAll(List<? extends DomainEvent> events) {
    Objects.requireNonNull(events, "events")
        .forEach(event -> publish(Objects.requireNonNull(event, "event")));
  }
}
