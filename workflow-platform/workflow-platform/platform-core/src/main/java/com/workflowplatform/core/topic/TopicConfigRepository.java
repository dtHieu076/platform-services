package com.workflowplatform.core.topic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/** Repository for topic_configs (UC-30, UC-31). */
public interface TopicConfigRepository extends JpaRepository<TopicConfigEntity, UUID> {

    Optional<TopicConfigEntity> findByTopicId(UUID topicId);
}
