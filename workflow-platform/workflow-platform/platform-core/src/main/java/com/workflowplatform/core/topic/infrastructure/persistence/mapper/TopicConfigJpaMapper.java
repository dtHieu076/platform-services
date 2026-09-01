package com.workflowplatform.core.topic.infrastructure.persistence.mapper;

import com.workflowplatform.core.topic.domain.model.TopicConfig;
import com.workflowplatform.core.topic.domain.valueobject.MaxRetryCount;
import com.workflowplatform.core.topic.domain.valueobject.RetryBackoffMillis;
import com.workflowplatform.core.topic.domain.valueobject.RetryTimeoutMillis;
import com.workflowplatform.core.topic.domain.valueobject.TopicConfigId;
import com.workflowplatform.core.topic.domain.valueobject.TopicId;
import com.workflowplatform.core.topic.infrastructure.persistence.entity.TopicConfigJpaEntity;

public final class TopicConfigJpaMapper {
    public TopicConfig toDomain(TopicConfigJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return new TopicConfig(
            TopicConfigId.of(entity.getId()),
            TopicId.of(entity.getTopicId()),
            MaxRetryCount.of(entity.getMaxRetryCount()),
            RetryBackoffMillis.of(entity.getRetryBackoffMillis()),
            RetryTimeoutMillis.of(entity.getRetryTimeoutMillis()),
            entity.getUpdatedAt(),
            entity.getUpdatedBy());
    }

    public TopicConfigJpaEntity toEntity(TopicConfig config) {
        var entity = new TopicConfigJpaEntity();
        entity.setId(config.id().value());
        entity.setTopicId(config.topicId().value());
        entity.setMaxRetryCount(config.maxRetryCount().value());
        entity.setRetryBackoffMillis(config.retryBackoffMillis().value());
        entity.setRetryTimeoutMillis(config.retryTimeoutMillis().value());
        entity.setUpdatedAt(config.updatedAt());
        entity.setUpdatedBy(config.updatedBy());
        return entity;
    }
}
