package com.workflowplatform.core.topic.interfaces.rest.mapper;

import com.workflowplatform.core.topic.application.command.UpdateTopicConfigCommand;
import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicConfigView;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import com.workflowplatform.core.topic.application.view.TopicListItemView;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import com.workflowplatform.core.topic.application.view.TopicPageView;
import com.workflowplatform.core.topic.interfaces.rest.request.ListTopicsRequest;
import com.workflowplatform.core.topic.interfaces.rest.request.UpdateTopicConfigRequest;
import com.workflowplatform.core.topic.interfaces.rest.response.TopicConfigResponse;
import com.workflowplatform.core.topic.interfaces.rest.response.TopicDetailResponse;
import com.workflowplatform.core.topic.interfaces.rest.response.TopicListItemResponse;
import com.workflowplatform.core.topic.interfaces.rest.response.TopicLookupResponse;
import com.workflowplatform.core.topic.interfaces.rest.response.TopicPageResponse;
import java.util.UUID;

public final class TopicRestMapper {
    public ListTopicsQuery toQuery(String environment, ListTopicsRequest request) {
        return new ListTopicsQuery(environment, request.page() <= 0 ? 1 : request.page(), request.pageSize() <= 0 ? 20 : request.pageSize(), request.keyword(), request.status(), defaultValue(request.sortBy(), "name"), defaultValue(request.sortDir(), "asc"));
    }
    public GetTopicByIdQuery toQuery(String environment, UUID topicId) { return new GetTopicByIdQuery(environment, topicId); }
    public LookupTopicsQuery toLookupQuery(String environment, String keyword, int limit) { return new LookupTopicsQuery(environment, keyword, limit); }
    public UpdateTopicConfigCommand toCommand(String environment, UUID topicId, UpdateTopicConfigRequest request) { return new UpdateTopicConfigCommand(environment, topicId, request.maxRetryCount(), request.retryBackoffMillis(), request.retryTimeoutMillis(), request.reason()); }
    public TopicPageResponse toResponse(TopicPageView view) { return new TopicPageResponse(view.items().stream().map(this::toResponse).toList(), view.totalItems(), view.page(), view.pageSize()); }
    public TopicListItemResponse toResponse(TopicListItemView view) { return new TopicListItemResponse(view.id(), view.name(), view.description(), view.status(), view.maxRetryCount(), view.retryBackoffMillis(), view.retryTimeoutMillis(), view.createdAt(), view.updatedAt()); }
    public TopicDetailResponse toResponse(TopicDetailView view) { return new TopicDetailResponse(view.id(), view.environmentId(), view.name(), view.description(), view.status(), toResponse(view.config()), view.createdAt(), view.updatedAt()); }
    public TopicLookupResponse toResponse(TopicLookupView view) { return new TopicLookupResponse(view.id(), view.name(), view.status()); }
    public TopicConfigResponse toResponse(TopicConfigView view) { return view == null ? null : new TopicConfigResponse(view.id(), view.topicId(), view.maxRetryCount(), view.retryBackoffMillis(), view.retryTimeoutMillis(), view.updatedAt(), view.updatedBy()); }
    private String defaultValue(String value, String defaultValue) { return value == null || value.isBlank() ? defaultValue : value; }
}
