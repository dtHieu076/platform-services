package com.workflow_platform.core.service.dto;

import lombok.Value;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.UUID;

@Value
public class RegisterServiceRequest {
    @NotBlank(message = "Service name is required")
    String name;
    @NotBlank(message = "Display name is required")
    String displayName;
    String description;
    UUID ownerTeamId;
    String communicationMode;
    String kafkaCommandTopic;
    String kafkaResultTopic;
    Integer maxConcurrentTasks;
    BigDecimal maxTasksPerSecond;
}
