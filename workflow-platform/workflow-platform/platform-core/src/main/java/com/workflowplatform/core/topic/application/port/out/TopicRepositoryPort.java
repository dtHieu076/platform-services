package com.workflowplatform.core.topic.application.port.out;

import com.workflowplatform.core.topic.domain.model.Topic;

import java.util.Optional;
import java.util.UUID;

public interface TopicRepositoryPort {

    Optional<Topic> findById(
            UUID environmentId,
            UUID topicId
    );

    Optional<Topic> findByName(
            UUID environmentId,
            String name
    );

    boolean existsByName(
            UUID environmentId,
            String name,
            UUID excludingTopicId
    );

    Topic save(Topic topic);
}