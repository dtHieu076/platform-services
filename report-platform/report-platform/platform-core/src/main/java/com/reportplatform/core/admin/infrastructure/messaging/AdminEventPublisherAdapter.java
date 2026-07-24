package com.reportplatform.core.admin.infrastructure.messaging;

import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class AdminEventPublisherAdapter implements AdminEventPublisher {

    private final ApplicationEventPublisher springPublisher;

    public AdminEventPublisherAdapter(ApplicationEventPublisher springPublisher) {
        this.springPublisher = Objects.requireNonNull(springPublisher);
    }

    @Override
    public void publish(DomainEvent event) {
        springPublisher.publishEvent(Objects.requireNonNull(event));
    }
}
