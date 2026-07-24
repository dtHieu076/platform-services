package com.reportplatform.core.incomingdata.infrastructure.messaging;

import com.reportplatform.core.incomingdata.application.port.out.IncomingDataEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class IncomingDataEventPublisherAdapter implements IncomingDataEventPublisher {
    private final ApplicationEventPublisher springPub;
    public IncomingDataEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
