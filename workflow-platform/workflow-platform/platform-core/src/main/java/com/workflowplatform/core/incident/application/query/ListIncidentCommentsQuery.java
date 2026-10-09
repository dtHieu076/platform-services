package com.workflowplatform.core.incident.application.query;

import java.util.UUID;

public record ListIncidentCommentsQuery(UUID environmentId, UUID incidentId) {}
