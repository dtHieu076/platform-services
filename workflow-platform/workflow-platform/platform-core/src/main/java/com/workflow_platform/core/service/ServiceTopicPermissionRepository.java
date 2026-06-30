package com.workflow_platform.core.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceTopicPermissionRepository extends JpaRepository<ServiceTopicPermissionEntity, UUID> {
    Optional<ServiceTopicPermissionEntity> findByServiceIdAndTopicIdAndRevokedAtIsNull(UUID serviceId, UUID topicId);
}
