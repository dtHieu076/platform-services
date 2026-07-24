package com.workflowplatform.core.alert;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "alert_notifications")
public class AlertNotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "alert_rule_id", nullable = false)
    private UUID alertRuleId;

    @Column(name = "triggered_value", nullable = false)
    private java.math.BigDecimal triggeredValue;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "sent_successfully", nullable = false)
    private boolean sentSuccessfully;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;
}