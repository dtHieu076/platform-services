package com.reportplatform.core.job.infrastructure.messaging;

import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.shared.domain.DomainEvent;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class JobEventPublisherAdapter implements JobEventPublisher {
    private final ApplicationEventPublisher springPub;
    public JobEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
