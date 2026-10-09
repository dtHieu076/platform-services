package com.workflowplatform.core.incident.application.view;

import java.time.Instant;
import java.util.UUID;

public record IncidentLookupView(
    UUID incidentId, String incidentType, String status, Instant createdAt) {}
