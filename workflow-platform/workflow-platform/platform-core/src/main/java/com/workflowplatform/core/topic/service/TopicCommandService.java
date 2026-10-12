package com.workflowplatform.core.topic.service;

import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.topic.dto.request.UpdateTopicConfigRequest;
import com.workflowplatform.core.topic.dto.response.TopicDetailResponse;
import java.util.UUID;

public interface TopicCommandService {

  TopicDetailResponse updateConfig(
      UUID environmentId, UUID topicId, UpdateTopicConfigRequest request, ActorPrincipal actor);
}
