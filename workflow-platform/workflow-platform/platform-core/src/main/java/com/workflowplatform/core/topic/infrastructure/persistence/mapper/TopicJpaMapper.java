package com.workflowplatform.core.topic.infrastructure.persistence.mapper;

import com.workflowplatform.core.topic.domain.model.Topic;
import com.workflowplatform.core.topic.domain.model.TopicConfig;
import com.workflowplatform.core.topic.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.topic.domain.valueobject.TopicDescription;
import com.workflowplatform.core.topic.domain.valueobject.TopicId;
import com.workflowplatform.core.topic.domain.valueobject.TopicName;
import com.workflowplatform.core.topic.domain.valueobject.TopicStatus;
import com.workflowplatform.core.topic.infrastructure.persistence.entity.TopicJpaEntity;

public final class TopicJpaMapper {
    public Topic toDomain(TopicJpaEntity entity, TopicConfig config) {
        return new Topic(
            TopicId.of(entity.getId()),
            EnvironmentId.of(entity.getEnvironmentId()),
            TopicName.of(entity.getName()),
            TopicDescription.of(entity.getDescription()),
            TopicStatus.of(entity.getStatus()),
            config,
            entity.getCreatedAt(),
            entity.getUpdatedAt());
    }

    public TopicJpaEntity toEntity(Topic topic) {
        var entity = new TopicJpaEntity();
        entity.setId(topic.id().value());
        entity.setEnvironmentId(topic.environmentId().value());
        entity.setName(topic.name().value());
        entity.setDescription(topic.description() == null ? null : topic.description().value());
        entity.setStatus(topic.status().value());
        entity.setCreatedAt(topic.createdAt());
        entity.setUpdatedAt(topic.updatedAt());
        return entity;
    }
}
