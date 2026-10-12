package com.workflowplatform.core.realtime.integration.adapter;

import com.workflowplatform.core.realtime.integration.WorkerRosterPort;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkerRosterAdapter implements WorkerRosterPort {

  private final WorkerRepository registry;

  @Override
  public List<WorkerRosterEntry> findActiveByEnvironment(UUID environmentId) {
    if (environmentId == null) return List.of();

    return registry.findActiveWorkers().stream()
        .filter(w -> environmentId.equals(w.environmentId()))
        .map(
            w ->
                new WorkerRosterEntry(
                    w.workerId(), w.serviceId(), w.grantedTopics(), w.lastHeartbeat()))
        .toList();
  }
}
