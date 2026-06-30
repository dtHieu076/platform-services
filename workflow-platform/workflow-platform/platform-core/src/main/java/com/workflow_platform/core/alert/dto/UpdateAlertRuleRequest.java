package com.workflow_platform.core.alert.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAlertRuleRequest {
    private String name;
    private String description;
    private String metricType;
    private String conditionOperator;
    private BigDecimal thresholdValue;
    private Integer evaluationWindowMinutes;
    private UUID scopeProcessId;
    private UUID scopeServiceId;
    private UUID scopeTopicId;
    private UUID notificationChannelId;
    private Boolean isEnabled;
    private Integer cooldownMinutes;
}