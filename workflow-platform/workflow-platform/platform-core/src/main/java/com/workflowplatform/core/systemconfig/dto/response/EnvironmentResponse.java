package com.workflowplatform.core.systemconfig.dto.response;

import java.time.Instant;
import java.util.UUID;

public record EnvironmentResponse(
    UUID id,
    String name,
    String displayName,
    String description,
    boolean production,
    Instant createdAt,
    Instant updatedAt) {}
