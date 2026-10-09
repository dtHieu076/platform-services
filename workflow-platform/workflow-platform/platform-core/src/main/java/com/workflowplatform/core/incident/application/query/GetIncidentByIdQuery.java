package com.workflowplatform.core.incident.application.query;

import java.util.UUID;

public record GetIncidentByIdQuery(UUID environmentId, UUID incidentId) {}
