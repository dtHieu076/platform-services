package com.workflowplatform.core.topic.interfaces.rest.mapper;

import com.workflowplatform.core.topic.application.command.UpdateTopicConfigCommand;
import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.interfaces.rest.request.ListTopicsRequest;
import com.workflowplatform.core.topic.interfaces.rest.request.UpdateTopicConfigRequest;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public final class TopicRestMapper {
  public ListTopicsQuery toQuery(String environment, ListTopicsRequest request) {
    return new ListTopicsQuery(
        environment,
        request.page() <= 0 ? 1 : request.page(),
        request.pageSize() <= 0 ? 20 : request.pageSize(),
        request.keyword(),
        request.status(),
        defaultValue(request.sortBy(), "name"),
        defaultValue(request.sortDir(), "asc"));
  }

  public GetTopicByIdQuery toQuery(String environment, UUID topicId) {
    return new GetTopicByIdQuery(environment, topicId);
  }

  public LookupTopicsQuery toLookupQuery(String environment, String keyword, int limit) {
    return new LookupTopicsQuery(environment, keyword, limit);
  }

  public UpdateTopicConfigCommand toCommand(
      String environment, UUID topicId, UpdateTopicConfigRequest request) {
    return new UpdateTopicConfigCommand(
        environment,
        topicId,
        request.maxRetryCount(),
        request.retryBackoffMillis(),
        request.retryTimeoutMillis(),
        request.reason());
  }

  private String defaultValue(String value, String defaultValue) {
    return value == null || value.isBlank() ? defaultValue : value;
  }
}
