package com.workflowplatform.core.incident.integration.port;

import java.util.UUID;

public interface IncidentAuditPort {
    void record(String action, UUID incidentId, String reason, UUID actorId);
}