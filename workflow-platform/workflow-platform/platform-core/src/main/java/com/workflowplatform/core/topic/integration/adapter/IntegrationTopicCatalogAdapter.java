package com.workflowplatform.core.topic.integration.adapter;

import com.workflowplatform.core.integration.integration.port.IntegrationTopicCatalogPort;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** implement port của module integration */
@Component
@RequiredArgsConstructor
public final class IntegrationTopicCatalogAdapter implements IntegrationTopicCatalogPort {

  private final TopicRepository topics;

  @Override
  public Optional<TopicSummary> findById(UUID environmentId, UUID topicId) {
    return topics
        .findByIdAndEnvironmentId(topicId, environmentId)
        .map(topic -> new TopicSummary(topic.getId(), topic.getName(), topic.getStatus()));
  }
}
