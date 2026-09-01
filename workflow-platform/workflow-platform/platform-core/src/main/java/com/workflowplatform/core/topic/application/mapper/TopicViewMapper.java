package com.workflowplatform.core.topic.application.mapper;

import com.workflowplatform.core.topic.application.view.TopicDetailView;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import com.workflowplatform.core.topic.application.view.TopicListItemView;
import com.workflowplatform.core.topic.domain.model.Topic;

public final class TopicViewMapper {
    private final TopicConfigViewMapper configMapper;

    public TopicViewMapper(TopicConfigViewMapper configMapper) {
        this.configMapper = configMapper;
    }

    public TopicDetailView toDetail(Topic topic) {
        return new TopicDetailView(
            topic.id().value(),
            topic.environmentId().value(),
            topic.name().value(),
            topic.description() == null ? null : topic.description().value(),
            topic.status().value(),
            configMapper.toView(topic.config()),
            topic.createdAt(),
            topic.updatedAt());
    }

    public TopicListItemView toListItem(Topic topic) {
        var config = topic.config();
        return new TopicListItemView(
            topic.id().value(),
            topic.name().value(),
            topic.description() == null ? null : topic.description().value(),
            topic.status().value(),
            config == null ? null : config.maxRetryCount().value(),
            config == null ? null : config.retryBackoffMillis().value(),
            config == null ? null : config.retryTimeoutMillis().value(),
            topic.createdAt(),
            topic.updatedAt());
    }

    public TopicLookupView toLookup(Topic topic) {
        return new TopicLookupView(topic.id().value(), topic.name().value(), topic.status().value());
    }
}
