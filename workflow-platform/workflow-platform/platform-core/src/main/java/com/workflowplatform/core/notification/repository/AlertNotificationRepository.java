package com.workflowplatform.core.notification.repository;

import com.workflowplatform.core.notification.entity.AlertNotificationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertNotificationRepository extends JpaRepository<AlertNotificationEntity, UUID> {}
