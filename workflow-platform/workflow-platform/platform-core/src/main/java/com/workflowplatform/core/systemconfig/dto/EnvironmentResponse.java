package com.workflowplatform.core.systemconfig.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvironmentResponse {
    private UUID id;
    private String name;
    private String displayName;
    private String description;
    private Boolean isProduction;
    private Instant createdAt;
    private Instant updatedAt;
}
