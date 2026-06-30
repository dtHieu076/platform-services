package com.workflow_platform.core.alert;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "alert_rules")
public class AlertRuleEntity extends BaseEntity {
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
}
