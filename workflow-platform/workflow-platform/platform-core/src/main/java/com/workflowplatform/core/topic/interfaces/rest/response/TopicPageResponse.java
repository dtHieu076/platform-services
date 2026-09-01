package com.workflowplatform.core.topic.interfaces.rest.response;

import java.util.List;

public record TopicPageResponse(List<TopicListItemResponse> items, long totalItems, int page, int pageSize) {
}
