package com.reportplatform.core.sharepermission.application.port.out;

import com.reportplatform.core.shared.domain.DomainEvent;

import java.util.List;

public interface SharePermissionEventPublisher {
    void publish(DomainEvent event);
    default void publishAll(List<? extends DomainEvent> events) { events.forEach(this::publish); }
}
