package com.workflowplatform.core.worker.infrastructure.integration;

import com.workflowplatform.core.integration.application.port.out.ServiceWorkerCountPort;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class IntegrationServiceWorkerCountAdapter implements ServiceWorkerCountPort {

    private final WorkerRegistryPort registry;

    public IntegrationServiceWorkerCountAdapter(WorkerRegistryPort registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public Map<UUID, Long> countActiveWorkers(UUID environmentId, Collection<UUID> serviceIds) {
        Objects.requireNonNull(environmentId, "environmentId");

        if (serviceIds == null || serviceIds.isEmpty()) {
            return Map.of();
        }

        Set<UUID> requestedServiceIds = Set.copyOf(serviceIds);
        Map<UUID, Long> result = new HashMap<>();

        requestedServiceIds.forEach(serviceId -> result.put(serviceId, 0L));

        registry.findActiveWorkers().stream()
                .filter(worker -> worker.environmentId() != null && environmentId.equals(worker.environmentId().value()))
                .filter(worker -> worker.serviceId() != null && requestedServiceIds.contains(worker.serviceId().value()))
                .forEach(worker -> result.merge(worker.serviceId().value(), 1L, Long::sum));

        return Map.copyOf(result);
    }
}