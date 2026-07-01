package com.yourplatform.core.alert.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertRuleResponse {
    private UUID id;
    private String name;
    private String metricType;
    private String comparisonOperator;
    private Double thresholdValue;
    private Integer windowMinutes;
    private List<UUID> notificationChannelIds;
    private Boolean enabled;
    private OffsetDateTime createdAt;
}
