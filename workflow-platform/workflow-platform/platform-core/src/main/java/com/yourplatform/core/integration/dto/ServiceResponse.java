package com.yourplatform.core.integration.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceResponse {
    private UUID id;
    private String name;
    private String displayName;
    private String status;
    private String communicationMode;
    private UUID ownerTeamId;
    private String ownerTeamName;
    private OffsetDateTime createdAt;
}
