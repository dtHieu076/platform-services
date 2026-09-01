package com.workflowplatform.core.topic.infrastructure.persistence.adapter;

import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.domain.model.Topic;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicConfigJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicConfigSpringDataRepository;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicSpringDataRepository;
import java.util.Optional;
import java.util.UUID;

public final class JpaTopicRepositoryAdapter implements TopicRepositoryPort {
    private final TopicSpringDataRepository topics;
    private final TopicConfigSpringDataRepository configs;
    private final TopicJpaMapper topicMapper;
    private final TopicConfigJpaMapper configMapper;

    public JpaTopicRepositoryAdapter(TopicSpringDataRepository topics, TopicConfigSpringDataRepository configs, TopicJpaMapper topicMapper, TopicConfigJpaMapper configMapper) {
        this.topics = topics;
        this.configs = configs;
        this.topicMapper = topicMapper;
        this.configMapper = configMapper;
    }

    @Override
    public Optional<Topic> findById(UUID environmentId, UUID topicId) {
        return topics.findByIdAndEnvironmentId(topicId, environmentId)
            .map(topic -> topicMapper.toDomain(topic, configs.findByTopicId(topic.getId()).map(configMapper::toDomain).orElse(null)));
    }

    @Override
    public boolean existsByName(UUID environmentId, String name, UUID excludingTopicId) {
        return topics.existsByEnvironmentIdAndNameAndIdNot(environmentId, name, excludingTopicId);
    }

    @Override
    public Topic save(Topic topic) {
        topics.save(topicMapper.toEntity(topic));
        if (topic.config() != null) {
            configs.save(configMapper.toEntity(topic.config()));
        }
        return findById(topic.environmentId().value(), topic.id().value()).orElseThrow();
    }
}
