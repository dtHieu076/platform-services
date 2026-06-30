package com.workflow_platform.core.environment.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.UUID;

@Value
public class EnvironmentResponse {
    UUID id;
    String name;
    String displayName;
    String description;
    boolean isProduction;
    ZonedDateTime createdAt;
    ZonedDateTime updatedAt;
}
