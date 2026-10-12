package com.workflowplatform.core.topic.repository;

import com.workflowplatform.core.topic.entity.TopicConfigEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicConfigRepository extends JpaRepository<TopicConfigEntity, UUID> {

  Optional<TopicConfigEntity> findByTopicId(UUID topicId);
}
