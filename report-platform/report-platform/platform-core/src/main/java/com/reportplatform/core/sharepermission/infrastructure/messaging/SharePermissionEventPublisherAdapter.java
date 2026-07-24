package com.reportplatform.core.sharepermission.infrastructure.messaging;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionEventPublisher;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

public final class SharePermissionEventPublisherAdapter implements SharePermissionEventPublisher {
    private final ApplicationEventPublisher springPub;
    public SharePermissionEventPublisherAdapter(ApplicationEventPublisher springPub) {
        this.springPub = Objects.requireNonNull(springPub);
    }
    @Override public void publish(DomainEvent event) {
        springPub.publishEvent(Objects.requireNonNull(event));
    }
}
