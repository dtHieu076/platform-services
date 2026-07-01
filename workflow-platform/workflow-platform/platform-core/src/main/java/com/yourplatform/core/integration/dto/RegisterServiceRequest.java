package com.yourplatform.core.integration.dto;

import lombok.*;
import java.math.BigDecimal;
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
    private String communicationMode; // rest_polling | kafka
    private String kafkaCommandTopic;
    private String kafkaResultTopic;
    private Integer maxConcurrentTasks;
    private BigDecimal maxTasksPerSecond;
}
