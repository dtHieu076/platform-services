package com.workflowplatform.core.integration.integration;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface ServiceTopicWorkerCountPort {

  Map<String, Long> countActiveWorkersByTopic(
      UUID environmentId, UUID serviceId, Collection<String> topicNames);
}
