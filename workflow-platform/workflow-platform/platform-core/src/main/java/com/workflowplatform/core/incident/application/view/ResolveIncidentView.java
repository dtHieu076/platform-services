package com.workflowplatform.core.incident.application.view;

import java.time.Instant;
import java.util.UUID;

public record ResolveIncidentView(
    UUID incidentId, String status, Instant resolvedAt, UUID resolvedBy) {}
