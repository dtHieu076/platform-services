package com.workflowplatform.core.integration.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateServiceRequest {
    private String displayName;
    private String description;
    private String communicationMode;
    private Integer maxConcurrentTasks;
    private java.math.BigDecimal maxTasksPerSecond;
}
