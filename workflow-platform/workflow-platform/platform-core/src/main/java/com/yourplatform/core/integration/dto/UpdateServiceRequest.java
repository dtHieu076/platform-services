package com.yourplatform.core.integration.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateServiceRequest {
    private String displayName;
    private String description;
    private String communicationMode;
    private String kafkaCommandTopic;
    private String kafkaResultTopic;
    private Integer maxConcurrentTasks;
    private BigDecimal maxTasksPerSecond;
}
