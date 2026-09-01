package com.workflowplatform.core.incident.application.port.out;

public interface IncidentAuditPort { void record(String action, java.util.UUID incidentId, String reason, java.util.UUID actorId); }
