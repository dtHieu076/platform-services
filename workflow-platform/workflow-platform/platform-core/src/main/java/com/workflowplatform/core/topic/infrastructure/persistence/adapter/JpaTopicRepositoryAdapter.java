package com.workflowplatform.core.topic.infrastructure.persistence.adapter;

import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.domain.model.Topic;
import com.workflowplatform.core.topic.infrastructure.persistence.entity.TopicJpaEntity;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicConfigJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicConfigSpringDataRepository;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicSpringDataRepository;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JpaTopicRepositoryAdapter
        implements TopicRepositoryPort {

    private final TopicSpringDataRepository topics;

    private final TopicConfigSpringDataRepository configs;

    private final TopicJpaMapper topicMapper;

    private final TopicConfigJpaMapper configMapper;

    public JpaTopicRepositoryAdapter(
            TopicSpringDataRepository topics,
            TopicConfigSpringDataRepository configs,
            TopicJpaMapper topicMapper,
            TopicConfigJpaMapper configMapper
    ) {
        this.topics = Objects.requireNonNull(
                topics,
                "topics"
        );

        this.configs = Objects.requireNonNull(
                configs,
                "configs"
        );

        this.topicMapper = Objects.requireNonNull(
                topicMapper,
                "topicMapper"
        );

        this.configMapper = Objects.requireNonNull(
                configMapper,
                "configMapper"
        );
    }

    @Override
    public Optional<Topic> findById(
            UUID environmentId,
            UUID topicId
    ) {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                topicId,
                "topicId is required"
        );

        return topics
                .findByIdAndEnvironmentId(
                        topicId,
                        environmentId
                )
                .map(this::toDomain);
    }

    @Override
    public Optional<Topic> findByName(
            UUID environmentId,
            String name
    ) {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                name,
                "name is required"
        );

        String normalizedName = name.trim();

        if (normalizedName.isBlank()) {
            return Optional.empty();
        }

        return topics
                .findByEnvironmentIdAndName(
                        environmentId,
                        normalizedName
                )
                .map(this::toDomain);
    }

    @Override
    public boolean existsByName(
            UUID environmentId,
            String name,
            UUID excludingTopicId
    ) {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                name,
                "name is required"
        );

        Objects.requireNonNull(
                excludingTopicId,
                "excludingTopicId is required"
        );

        return topics
                .existsByEnvironmentIdAndNameAndIdNot(
                        environmentId,
                        name.trim(),
                        excludingTopicId
                );
    }

    @Override
    public Topic save(Topic topic) {
        Objects.requireNonNull(
                topic,
                "topic is required"
        );

        TopicJpaEntity savedEntity =
                topics.save(
                        topicMapper.toEntity(topic)
                );

        if (topic.config() != null) {
            configs.save(
                    configMapper.toEntity(
                            topic.config()
                    )
            );
        }

        return toDomain(savedEntity);
    }

    private Topic toDomain(
            TopicJpaEntity entity
    ) {
        return topicMapper.toDomain(
                entity,
                configs.findByTopicId(
                                entity.getId()
                        )
                        .map(configMapper::toDomain)
                        .orElse(null)
        );
    }
}