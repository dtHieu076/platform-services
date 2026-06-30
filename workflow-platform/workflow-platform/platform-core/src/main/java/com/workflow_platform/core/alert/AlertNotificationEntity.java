package com.workflow_platform.core.alert;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "alert_notifications")
public class AlertNotificationEntity extends BaseEntity {
    private UUID alertRuleId;
    private BigDecimal triggeredValue;
    private String deliveryStatus;
    private String deliveryError;
    private ZonedDateTime triggeredAt;
}
