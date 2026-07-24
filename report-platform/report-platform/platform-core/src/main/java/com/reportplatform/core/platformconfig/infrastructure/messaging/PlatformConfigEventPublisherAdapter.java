package com.reportplatform.core.platformconfig.infrastructure.messaging;

import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class PlatformConfigEventPublisherAdapter implements PlatformConfigEventPublisher {
    private final ApplicationEventPublisher springPub;
    public PlatformConfigEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
