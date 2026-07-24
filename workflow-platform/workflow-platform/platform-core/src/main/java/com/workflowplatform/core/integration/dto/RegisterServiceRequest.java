package com.workflowplatform.core.integration.dto;

import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterServiceRequest {
    private String name;
    private String displayName;
    private String description;
    private UUID ownerTeamId;
    private String communicationMode;
    private Integer maxConcurrentTasks;
    private java.math.BigDecimal maxTasksPerSecond;
}
