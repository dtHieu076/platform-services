package com.workflowplatform.core.notification.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "alert_rules")
public class AlertRuleJpaEntity {
    @Id public UUID id;
    public UUID environmentId;
    public String name;
    public String metricType;
    public String comparisonOperator;
    public BigDecimal thresholdValue;
    public Integer windowMinutes;
    public UUID ownerTeamId;
    public UUID notificationChannelId;
    public Boolean enabled;
    public UUID createdBy;
    public Instant createdAt;
    public Instant updatedAt;
}
