package com.workflowplatform.core.topic.integration;

import java.util.Map;
import java.util.UUID;

public interface TopicAuditPort {

  void recordConfigUpdated(
      UUID environmentId,
      UUID topicId,
      Map<String, Object> beforeState,
      Map<String, Object> afterState,
      String reason,
      UUID actorId);
}
