package com.workflowplatform.core.alert;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/** Repository for notification_channels (UC-57). */
public interface NotificationChannelRepository extends JpaRepository<NotificationChannelEntity, UUID> {

    Page<NotificationChannelEntity> findByEnvironmentId(UUID environmentId, Pageable pageable);

    Optional<NotificationChannelEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}
