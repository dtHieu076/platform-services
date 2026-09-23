package com.workflowplatform.core.notification.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "alert_notifications")
public class AlertNotificationJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "environment_id", nullable = false)
    public UUID environmentId;

    @Column(name = "alert_rule_id", nullable = false)
    public UUID alertRuleId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json", nullable = false, columnDefinition = "jsonb")
    public Map<String, Object> payload;

    @Column(name = "triggered_at", nullable = false)
    public Instant triggeredAt;
}
