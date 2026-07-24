package com.reportplatform.core.tenant.infrastructure.messaging;

import com.reportplatform.core.shared.domain.DomainEvent;
import com.reportplatform.core.tenant.application.port.out.TenantEventPublisher;

import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

/**
 * Impl EventPublisher qua Spring ApplicationEventPublisher (in-VM).
 * Feature khác subscribe qua @EventListener.
 *
 * <p>Nếu sau này cần cross-service → thay bằng KafkaTenantEventPublisherAdapter,
 * KHÔNG sờ vào application/domain.
 */
public final class TenantEventPublisherAdapter implements TenantEventPublisher {

    private final ApplicationEventPublisher springPublisher;

    public TenantEventPublisherAdapter(ApplicationEventPublisher springPublisher) {
        this.springPublisher = Objects.requireNonNull(springPublisher, "springPublisher");
    }

    @Override
    public void publish(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        springPublisher.publishEvent(event);
    }
}
