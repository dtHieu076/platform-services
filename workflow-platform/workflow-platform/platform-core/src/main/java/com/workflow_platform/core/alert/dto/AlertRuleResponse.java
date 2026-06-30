package com.workflow_platform.core.alert.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertRuleResponse {
    private UUID id;
    private UUID environmentId;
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
    private boolean isEnabled;
    private int cooldownMinutes;
    private UUID createdBy;
    private ZonedDateTime createdAt;
    private ZonedDateTime updatedAt;
}