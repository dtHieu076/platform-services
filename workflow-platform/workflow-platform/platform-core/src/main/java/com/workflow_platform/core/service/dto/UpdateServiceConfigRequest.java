package com.workflow_platform.core.service.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateServiceConfigRequest {
    private String communicationMode;
    private String kafkaCommandTopic;
    private String kafkaResultTopic;
    private Integer maxConcurrentTasks;
    private BigDecimal maxTasksPerSecond;
}