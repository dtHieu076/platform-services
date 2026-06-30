package com.workflow_platform.core.alert;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AlertNotificationRepository extends JpaRepository<AlertNotificationEntity, UUID> {
    List<AlertNotificationEntity> findByAlertRuleId(UUID alertRuleId);
}
