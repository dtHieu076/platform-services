package com.workflowplatform.core.selfhealing.integration.workersession;

import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JobgatewayWorkerSessionSourceAdapter implements WorkerSessionSourcePort {

  private final WorkerSessionRegistry registry;

  @Override
  public List<WorkerSnapshot> findActiveSessions(String serviceId) {
    if (serviceId == null || serviceId.isBlank()) return List.of();
    return registry.findByServiceId(serviceId).stream().map(this::toSnapshot).toList();
  }

  @Override
  public Optional<WorkerSnapshot> findByWorkerId(String workerId) {
    if (workerId == null || workerId.isBlank()) return Optional.empty();
    return registry.all().stream()
        .filter(s -> workerId.equals(s.getWorkerId()))
        .findFirst()
        .map(this::toSnapshot);
  }

  private WorkerSnapshot toSnapshot(WorkerSession s) {
    var p = s.getPrincipal();
    long lastHb = s.getLastHeartbeatAt().get();
    Instant lastHeartbeat =
        lastHb <= 0L
            ? (s.getRegisteredAt() != null ? s.getRegisteredAt() : Instant.EPOCH)
            : Instant.ofEpochMilli(lastHb);
    return new WorkerSnapshot(
        s.getWorkerId(),
        p.serviceId(),
        p.environmentId(),
        s.getSdkVersion(),
        List.copyOf(s.getGrantedTopics()),
        s.getRegisteredAt(),
        lastHeartbeat,
        s.supportsContextPull());
  }
}
