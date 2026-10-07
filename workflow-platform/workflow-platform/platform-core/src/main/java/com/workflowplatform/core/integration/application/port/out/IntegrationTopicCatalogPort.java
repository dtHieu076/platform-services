package com.workflowplatform.core.integration.application.port.out;
import java.util.Optional;
import java.util.UUID;
public interface IntegrationTopicCatalogPort {
    Optional<TopicSummary> findById(UUID environmentId, UUID topicId);
    record TopicSummary(UUID id, String name, String status) {}
}
