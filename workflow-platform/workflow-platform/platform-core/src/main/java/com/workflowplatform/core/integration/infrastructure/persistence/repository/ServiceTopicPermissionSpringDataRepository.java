package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceTopicPermissionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceTopicPermissionSpringDataRepository
        extends JpaRepository<
                ServiceTopicPermissionJpaEntity,
                UUID
        > {

    List<ServiceTopicPermissionJpaEntity>
            findByServiceIdAndRevokedAtIsNull(
                    UUID serviceId
            );

    Optional<ServiceTopicPermissionJpaEntity>
            findByServiceIdAndTopicIdAndRevokedAtIsNull(
                    UUID serviceId,
                    UUID topicId
            );

    List<ServiceTopicPermissionJpaEntity>
            findByServiceIdAndTopicIdOrderByGrantedAtDesc(
                    UUID serviceId,
                    UUID topicId
            );

    void deleteByServiceId(
            UUID serviceId
    );
}