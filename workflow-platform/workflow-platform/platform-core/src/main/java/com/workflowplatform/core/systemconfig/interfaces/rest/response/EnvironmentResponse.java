package com.workflowplatform.core.systemconfig.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record EnvironmentResponse(UUID id, String name, String displayName, String description, Boolean isProduction, Instant createdAt, Instant updatedAt) {
}
