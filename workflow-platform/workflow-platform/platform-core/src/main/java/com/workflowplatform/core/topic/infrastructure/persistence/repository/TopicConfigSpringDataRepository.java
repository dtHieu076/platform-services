package com.workflowplatform.core.topic.infrastructure.persistence.repository;

import com.workflowplatform.core.topic.infrastructure.persistence.entity.TopicConfigJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicConfigSpringDataRepository extends JpaRepository<TopicConfigJpaEntity, UUID> {
    Optional<TopicConfigJpaEntity> findByTopicId(UUID topicId);
}
