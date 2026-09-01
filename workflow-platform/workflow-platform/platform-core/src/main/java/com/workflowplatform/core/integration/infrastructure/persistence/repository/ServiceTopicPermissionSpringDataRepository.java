package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceTopicPermissionJpaEntity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceTopicPermissionSpringDataRepository
        extends JpaRepository<ServiceTopicPermissionJpaEntity, UUID> {

    List<ServiceTopicPermissionJpaEntity> findByServiceIdAndRevokedAtIsNull(UUID serviceId);

    void deleteByServiceId(UUID serviceId);

    List<ServiceTopicPermissionJpaEntity> findByServiceIdAndTopicIdInAndRevokedAtIsNull(
                    UUID serviceId,
                    Set<UUID> topicIds
                );
}