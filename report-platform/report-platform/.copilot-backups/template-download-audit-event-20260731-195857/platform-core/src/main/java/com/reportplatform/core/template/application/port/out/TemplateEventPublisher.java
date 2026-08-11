package com.reportplatform.core.template.application.port.out;

import com.reportplatform.core.shared.domain.DomainEvent;

import java.util.List;

public interface TemplateEventPublisher {
    void publish(DomainEvent event);
    default void publishAll(List<? extends DomainEvent> events) { events.forEach(this::publish); }
}
