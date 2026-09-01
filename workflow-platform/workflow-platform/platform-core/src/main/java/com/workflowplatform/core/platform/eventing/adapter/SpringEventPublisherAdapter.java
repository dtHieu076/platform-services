package com.workflowplatform.core.platform.eventing.adapter;

import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;

import com.workflowplatform.core.shared.application.port.out.EventPublisher;
import com.workflowplatform.core.shared.domain.event.DomainEvent;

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
