package com.workflowplatform.core.integration.integration.port;

import java.util.Optional;
import java.util.UUID;

public interface IntegrationTopicCatalogPort {

  Optional<TopicSummary> findById(UUID environmentId, UUID topicId);

  record TopicSummary(UUID id, String name, String status) {}
}
