package com.workflowplatform.core.integration.integration;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface ServiceWorkerCountPort {

  Map<UUID, Long> countActiveWorkers(UUID environmentId, Collection<UUID> serviceIds);
}
