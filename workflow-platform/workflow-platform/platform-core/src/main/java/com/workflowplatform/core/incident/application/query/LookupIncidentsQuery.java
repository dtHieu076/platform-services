package com.workflowplatform.core.incident.application.query;

import java.util.UUID;

public record LookupIncidentsQuery(UUID environmentId, String search, int limit) {}
