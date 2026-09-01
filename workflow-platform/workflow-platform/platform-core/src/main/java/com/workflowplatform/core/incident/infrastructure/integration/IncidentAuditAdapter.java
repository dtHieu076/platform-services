package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.IncidentAuditPort;

public final class IncidentAuditAdapter implements IncidentAuditPort { public void record(String action, java.util.UUID incidentId, String reason, java.util.UUID actorId){} }
