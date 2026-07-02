package com.yourplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Repository for service_topic_permissions (UC-35). */
public interface ServiceTopicPermissionRepository extends JpaRepository<ServiceTopicPermissionEntity, UUID>,
        ServiceTopicPermissionRepositoryCustom {

    List<UUID> findActiveTopicIdsByServiceId(UUID serviceId);
}
