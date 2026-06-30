package com.workflow_platform.core.alert.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertNotificationResponse {
    private UUID id;
    private UUID alertRuleId;
    private BigDecimal triggeredValue;
    private String deliveryStatus;
    private String deliveryError;
    private ZonedDateTime triggeredAt;
}