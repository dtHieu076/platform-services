package com.workflowplatform.core.platform.eventing.adapter;

import com.workflowplatform.core.shared.event.DomainEvent;
import com.workflowplatform.core.shared.port.EventPublisher;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;

public final class SpringEventPublisherAdapter implements EventPublisher {

  private final ApplicationEventPublisher publisher;

  public SpringEventPublisherAdapter(ApplicationEventPublisher publisher) {
    this.publisher = Objects.requireNonNull(publisher, "publisher");
  }

  @Override
  public void publish(DomainEvent event) {
    publisher.publishEvent(Objects.requireNonNull(event, "event"));
  }
}
