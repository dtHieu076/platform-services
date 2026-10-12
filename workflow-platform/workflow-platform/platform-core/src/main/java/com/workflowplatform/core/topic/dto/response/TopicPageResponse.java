package com.workflowplatform.core.topic.dto.response;

import java.util.List;

public record TopicPageResponse(
    List<TopicListItemResponse> items, long totalItems, int page, int pageSize) {

  public TopicPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}
