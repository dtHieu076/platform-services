package com.workflowplatform.core.alert;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for alert_notifications (delivery history of triggered
 * alert_rules).
 */
public interface AlertNotificationRepository extends JpaRepository<AlertNotificationEntity, UUID> {

    List<AlertNotificationEntity> findByAlertRuleIdOrderByTriggeredAtDesc(UUID alertRuleId);
}