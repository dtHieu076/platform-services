package com.reportplatform.core.template.infrastructure.messaging;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class TemplateEventPublisherAdapter implements TemplateEventPublisher {
    private final ApplicationEventPublisher springPub;
    public TemplateEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
