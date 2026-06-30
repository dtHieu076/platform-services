package com.workflow_platform.core.alert;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface NotificationChannelRepository extends JpaRepository<NotificationChannelEntity, UUID> {
    Optional<NotificationChannelEntity> findByName(String name);
}
