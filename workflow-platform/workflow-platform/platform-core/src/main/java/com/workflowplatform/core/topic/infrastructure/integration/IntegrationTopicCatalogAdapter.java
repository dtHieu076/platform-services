package com.workflowplatform.core.topic.infrastructure.integration;

import com.workflowplatform.core.integration.application.port.out.IntegrationTopicCatalogPort;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class IntegrationTopicCatalogAdapter implements IntegrationTopicCatalogPort {
  private final TopicRepositoryPort topics;

  public Optional<TopicSummary> findById(UUID environmentId, UUID topicId) {
    return topics
        .findById(environmentId, topicId)
        .map(
            topic ->
                new TopicSummary(topic.id().value(), topic.name().value(), topic.status().value()));
  }
}
