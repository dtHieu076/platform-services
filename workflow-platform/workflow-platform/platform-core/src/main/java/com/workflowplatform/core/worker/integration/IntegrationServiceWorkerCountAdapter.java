package com.workflowplatform.core.worker.integration;

import com.workflowplatform.core.integration.integration.ServiceWorkerCountPort;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** implement port ServiceWorkerCountPort của module integration */
@Component
@RequiredArgsConstructor
public final class IntegrationServiceWorkerCountAdapter implements ServiceWorkerCountPort {

  private final WorkerRepository registry;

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
        .filter(
            worker ->
                worker.environmentId() != null && environmentId.equals(worker.environmentId()))
        .filter(
            worker ->
                worker.serviceId() != null && requestedServiceIds.contains(worker.serviceId()))
        .forEach(worker -> result.merge(worker.serviceId(), 1L, Long::sum));

    return Map.copyOf(result);
  }
}
