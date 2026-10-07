package com.workflowplatform.core.worker.infrastructure.integration;

import com.workflowplatform.core.integration.application.port.out.ServiceTopicWorkerCountPort;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class IntegrationServiceTopicWorkerCountAdapter
        implements ServiceTopicWorkerCountPort {
    private final WorkerRegistryPort registry;

    public IntegrationServiceTopicWorkerCountAdapter(WorkerRegistryPort registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public Map<String, Long> countActiveWorkersByTopic(
            UUID environmentId,
            UUID serviceId,
            Collection<String> topicNames
    ) {
        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(serviceId, "serviceId");
        if (topicNames == null || topicNames.isEmpty()) {
            return Map.of();
        }
        Set<String> requestedTopics = Set.copyOf(topicNames);
        Map<String, Long> result = new LinkedHashMap<>();
        requestedTopics.forEach(topic -> result.put(topic, 0L));
        registry.findActiveWorkers().stream()
                .filter(worker -> environmentId.equals(worker.environmentId().value()))
                .filter(worker -> serviceId.equals(worker.serviceId().value()))
                .forEach(worker -> requestedTopics.stream()
                        .filter(worker.grantedTopics()::contains)
                        .forEach(topic -> result.merge(topic, 1L, Long::sum)));
        return Map.copyOf(result);
    }
}
