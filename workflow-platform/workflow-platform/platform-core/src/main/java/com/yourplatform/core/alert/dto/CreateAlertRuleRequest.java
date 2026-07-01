package com.yourplatform.core.alert.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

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
    private Boolean enabled;
}
