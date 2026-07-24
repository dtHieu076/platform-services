package com.reportplatform.core.provider.infrastructure.messaging;

import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class ProviderEventPublisherAdapter implements ProviderEventPublisher {
    private final ApplicationEventPublisher springPublisher;
    public ProviderEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPublisher = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPublisher.publishEvent(Objects.requireNonNull(event));
    }
}
