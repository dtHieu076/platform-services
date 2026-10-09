package com.workflowplatform.core.topic.application.mapper;

import com.workflowplatform.core.topic.application.view.TopicConfigView;
import com.workflowplatform.core.topic.domain.model.TopicConfig;
import org.springframework.stereotype.Component;

@Component
public final class TopicConfigViewMapper {
  public TopicConfigView toView(TopicConfig config) {
    if (config == null) {
      return null;
    }
    return new TopicConfigView(
        config.id().value(),
        config.topicId().value(),
        config.maxRetryCount().value(),
        config.retryBackoffMillis().value(),
        config.retryTimeoutMillis().value(),
        config.updatedAt(),
        config.updatedBy());
  }
}
