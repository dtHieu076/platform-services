package com.yourplatform.core.systemconfig.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
