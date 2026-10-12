package com.workflowplatform.core.notification.repository;

import com.workflowplatform.core.notification.entity.NotificationChannelEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationChannelRepository
    extends JpaRepository<NotificationChannelEntity, UUID> {

  Page<NotificationChannelEntity> findByEnvironmentId(UUID environmentId, Pageable pageable);
}
