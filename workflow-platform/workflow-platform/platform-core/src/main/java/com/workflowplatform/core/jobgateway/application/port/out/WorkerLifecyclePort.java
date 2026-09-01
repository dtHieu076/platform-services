package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface WorkerLifecyclePort {
    ActiveWorker register(WorkerRegistration registration);

    Optional<ActiveWorker> findActive(String workerId);

    HeartbeatResult heartbeat(
            String workerId,
            UUID serviceId,
            UUID environmentId,
            Map<String, Object> metadata,
            Instant heartbeatAt);

    record ActiveWorker(
            String workerId,
            UUID serviceId,
            UUID environmentId,
            List<String> grantedTopics,
            Instant registeredAt,
            Instant lastHeartbeat) {
        public ActiveWorker {
            grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
        }
    }

    record HeartbeatResult(boolean acknowledged, boolean requiresReregister, Instant lastHeartbeat) {
    }
}
