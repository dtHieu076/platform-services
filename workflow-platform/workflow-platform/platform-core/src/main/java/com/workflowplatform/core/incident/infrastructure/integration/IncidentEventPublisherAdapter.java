package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.IncidentEventPublisherPort;
import org.springframework.stereotype.Component;

@Component
public final class IncidentEventPublisherAdapter implements IncidentEventPublisherPort {
  public void publish(Object event) {}
}
