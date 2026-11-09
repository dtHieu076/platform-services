package com.workflowplatform.core.integration.integration.port;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Đếm active worker theo 2 chiều: theo service list (dashboard) và theo topic list (service detail).
 * Gộp từ ServiceWorkerCountPort + ServiceTopicWorkerCountPort.
 */
public interface ServiceWorkerRegistryPort {

    Map<UUID, Long> countActiveWorkers(UUID environmentId, Collection<UUID> serviceIds);

    Map<String, Long> countActiveWorkersByTopic(
            UUID environmentId, UUID serviceId, Collection<String> topicNames);
}