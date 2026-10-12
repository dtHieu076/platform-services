package com.workflowplatform.core.worker.integration;

import com.workflowplatform.core.integration.integration.ServiceTopicWorkerCountPort;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class IntegrationServiceTopicWorkerCountAdapter
    implements ServiceTopicWorkerCountPort {

  private final WorkerRepository registry;

  @Override
  public Map<String, Long> countActiveWorkersByTopic(
      UUID environmentId, UUID serviceId, Collection<String> topicNames) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");

    if (topicNames == null || topicNames.isEmpty()) {
      return Map.of();
    }

    Set<String> requestedTopics = Set.copyOf(topicNames);
    Map<String, Long> result = new LinkedHashMap<>();
    requestedTopics.forEach(topic -> result.put(topic, 0L));

    registry.findActiveWorkers().stream()
        .filter(worker -> environmentId.equals(worker.environmentId()))
        .filter(worker -> serviceId.equals(worker.serviceId()))
        .forEach(
            worker ->
                requestedTopics.stream()
                    .filter(worker::hasTopic)
                    .forEach(topic -> result.merge(topic, 1L, Long::sum)));

    return Map.copyOf(result);
  }
}
