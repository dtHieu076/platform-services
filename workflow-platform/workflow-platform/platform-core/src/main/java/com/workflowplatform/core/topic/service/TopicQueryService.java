package com.workflowplatform.core.topic.service;

import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.topic.dto.request.ListTopicsRequest;
import com.workflowplatform.core.topic.dto.request.LookupTopicsRequest;
import com.workflowplatform.core.topic.dto.response.TopicDetailResponse;
import com.workflowplatform.core.topic.dto.response.TopicLookupResponse;
import com.workflowplatform.core.topic.dto.response.TopicPageResponse;
import java.util.List;
import java.util.UUID;

public interface TopicQueryService {

  TopicPageResponse list(UUID environmentId, ListTopicsRequest request, ActorPrincipal actor);

  TopicDetailResponse detail(UUID environmentId, UUID topicId, ActorPrincipal actor);

  List<TopicLookupResponse> lookup(
      UUID environmentId, LookupTopicsRequest request, ActorPrincipal actor);
}
