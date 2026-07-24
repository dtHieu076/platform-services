package com.reportplatform.core.reportdefinition.infrastructure.messaging;

import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class ReportDefinitionEventPublisherAdapter implements ReportDefinitionEventPublisher {
    private final ApplicationEventPublisher springPub;
    public ReportDefinitionEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
