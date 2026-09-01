package com.workflowplatform.core.topic.infrastructure.persistence.repository;

import com.workflowplatform.core.topic.infrastructure.persistence.entity.TopicJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TopicSpringDataRepository extends JpaRepository<TopicJpaEntity, UUID>, JpaSpecificationExecutor<TopicJpaEntity> {
    Optional<TopicJpaEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
    boolean existsByEnvironmentIdAndNameAndIdNot(UUID environmentId, String name, UUID id);
}
