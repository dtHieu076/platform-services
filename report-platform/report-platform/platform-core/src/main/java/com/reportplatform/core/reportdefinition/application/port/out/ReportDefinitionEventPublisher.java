package com.reportplatform.core.reportdefinition.application.port.out;

import com.reportplatform.core.shared.domain.DomainEvent;

import java.util.List;

public interface ReportDefinitionEventPublisher {
    void publish(DomainEvent event);
    default void publishAll(List<? extends DomainEvent> events) { events.forEach(this::publish); }
}
