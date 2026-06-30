package com.workflow_platform.core.alert.dto;

import lombok.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAlertRuleRequest {
    @NotBlank(message = "Rule name is required")
    private String name;
    private String description;
    @NotBlank(message = "Metric type is required")
    private String metricType;
    @NotBlank(message = "Condition operator is required")
    private String conditionOperator;
    @NotNull(message = "Threshold value is required")
    private BigDecimal thresholdValue;
    private Integer evaluationWindowMinutes;
    private UUID scopeProcessId;
    private UUID scopeServiceId;
    private UUID scopeTopicId;
    @NotNull(message = "Notification channel ID is required")
    private UUID notificationChannelId;
    @Builder.Default
    private boolean isEnabled = true;
    @Builder.Default
    private int cooldownMinutes = 30;
}