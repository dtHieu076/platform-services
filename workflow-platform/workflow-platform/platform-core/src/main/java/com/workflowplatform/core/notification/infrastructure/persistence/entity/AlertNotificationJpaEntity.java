package com.workflowplatform.core.notification.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "alert_notifications")
public class AlertNotificationJpaEntity {
    @Id public UUID id;
    public UUID environmentId;
    public UUID alertRuleId;
    public String payloadJson;
    public Instant triggeredAt;
}
