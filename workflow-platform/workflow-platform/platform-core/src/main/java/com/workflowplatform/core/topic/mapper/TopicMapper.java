package com.workflowplatform.core.topic.mapper;

import com.workflowplatform.core.topic.dto.response.TopicConfigResponse;
import com.workflowplatform.core.topic.dto.response.TopicDetailResponse;
import com.workflowplatform.core.topic.dto.response.TopicListItemResponse;
import com.workflowplatform.core.topic.dto.response.TopicLookupResponse;
import com.workflowplatform.core.topic.entity.TopicConfigEntity;
import com.workflowplatform.core.topic.entity.TopicEntity;

public final class TopicMapper {

  private TopicMapper() {}

  // ============================================================
  // TOPIC
  // ============================================================

  public static TopicDetailResponse toDetail(TopicEntity topic, TopicConfigEntity config) {
    if (topic == null) {
      return null;
    }
    return new TopicDetailResponse(
        topic.getId(),
        topic.getEnvironmentId(),
        topic.getName(),
        topic.getDescription(),
        topic.getStatus(),
        toConfigResponse(config),
        topic.getCreatedAt(),
        topic.getUpdatedAt());
  }

  public static TopicListItemResponse toListItem(TopicEntity topic, TopicConfigEntity config) {
    if (topic == null) {
      return null;
    }
    return new TopicListItemResponse(
        topic.getId(),
        topic.getName(),
        topic.getDescription(),
        topic.getStatus(),
        config == null ? null : config.getMaxRetryCount(),
        config == null ? null : config.getRetryBackoffMillis(),
        config == null ? null : config.getRetryTimeoutMillis(),
        topic.getCreatedAt(),
        topic.getUpdatedAt());
  }

  public static TopicLookupResponse toLookup(TopicEntity topic) {
    if (topic == null) {
      return null;
    }
    return new TopicLookupResponse(topic.getId(), topic.getName(), topic.getStatus());
  }

  // ============================================================
  // CONFIG
  // ============================================================

  public static TopicConfigResponse toConfigResponse(TopicConfigEntity config) {
    if (config == null) {
      return null;
    }
    return new TopicConfigResponse(
        config.getId(),
        config.getTopicId(),
        config.getMaxRetryCount(),
        config.getRetryBackoffMillis(),
        config.getRetryTimeoutMillis(),
        config.getUpdatedAt(),
        config.getUpdatedBy());
  }
}
