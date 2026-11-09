package com.workflowplatform.core.worker.integration;

import com.workflowplatform.core.integration.integration.port.ServiceWorkerRegistryPort;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Adapter duy nhất cho {@link ServiceWorkerRegistryPort} của module integration.
 *
 * <p>Trước refactor integration module tách thành 2 port ({@code ServiceWorkerCountPort} và {@code
 * ServiceTopicWorkerCountPort}); nay đã gộp thành {@code ServiceWorkerRegistryPort}. Class này hợp
 * nhất logic đếm worker active theo service (dashboard) và theo topic (service detail).
 */
@Component
@RequiredArgsConstructor
public final class IntegrationServiceWorkerRegistryAdapter implements ServiceWorkerRegistryPort {

    private final WorkerRepository registry;

    // ============================================================
    // THEO SERVICE (dashboard)
    // ============================================================

    @Override
    public Map<UUID, Long> countActiveWorkers(
            UUID environmentId, Collection<UUID> serviceIds) {

        Objects.requireNonNull(environmentId, "environmentId");

        if (serviceIds == null || serviceIds.isEmpty()) {
            return Map.of();
        }

        Set<UUID> requestedServiceIds = Set.copyOf(serviceIds);
        Map<UUID, Long> result = new HashMap<>();
        requestedServiceIds.forEach(serviceId -> result.put(serviceId, 0L));

        registry.findActiveWorkers().stream()
                .filter(
                        worker -> worker.environmentId() != null && environmentId.equals(worker.environmentId()))
                .filter(
                        worker -> worker.serviceId() != null && requestedServiceIds.contains(worker.serviceId()))
                .forEach(worker -> result.merge(worker.serviceId(), 1L, Long::sum));

        return Map.copyOf(result);
    }

    // ============================================================
    // THEO TOPIC (service detail)
    // ============================================================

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
                        worker -> requestedTopics.stream()
                                .filter(worker::hasTopic)
                                .forEach(topic -> result.merge(topic, 1L, Long::sum)));

        return Map.copyOf(result);
    }
}