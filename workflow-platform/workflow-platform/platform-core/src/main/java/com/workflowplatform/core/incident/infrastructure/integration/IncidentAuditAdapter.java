package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.IncidentAuditPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class IncidentAuditAdapter implements IncidentAuditPort {
  public void record(String action, UUID incidentId, String reason, UUID actorId) {}
}
