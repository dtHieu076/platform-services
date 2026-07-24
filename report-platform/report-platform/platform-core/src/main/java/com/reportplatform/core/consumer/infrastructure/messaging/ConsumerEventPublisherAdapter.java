package com.reportplatform.core.consumer.infrastructure.messaging;

import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class ConsumerEventPublisherAdapter implements ConsumerEventPublisher {
    private final ApplicationEventPublisher springPub;
    public ConsumerEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
