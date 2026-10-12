package com.workflowplatform.core.incident.integration;

import java.util.UUID;

public interface TopicLookupPort {
  String topicName(UUID topicId);
}
