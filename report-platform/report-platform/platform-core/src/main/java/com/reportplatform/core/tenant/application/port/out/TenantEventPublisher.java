package com.reportplatform.core.tenant.application.port.out;

import com.reportplatform.core.shared.domain.DomainEvent;

import java.util.List;

/**
 * Port publish DomainEvent của tenant context.
 * Adapter impl: dùng Spring ApplicationEventPublisher (in-VM) hoặc Kafka.
 */
public interface TenantEventPublisher {

    void publish(DomainEvent event);

    default void publishAll(List<? extends DomainEvent> events) {
        events.forEach(this::publish);
    }
}
