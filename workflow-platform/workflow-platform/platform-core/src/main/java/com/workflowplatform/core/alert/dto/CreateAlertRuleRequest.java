package com.workflowplatform.core.alert.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

/**
 * Request payload for creating or updating an alert rule.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAlertRuleRequest {
    private String name;
    private String metricType;
    private String comparisonOperator;
    private Double thresholdValue;
    private Integer windowMinutes;
    private List<UUID> notificationChannelIds;
    private UUID ownerTeamId;
    private Boolean enabled;
}