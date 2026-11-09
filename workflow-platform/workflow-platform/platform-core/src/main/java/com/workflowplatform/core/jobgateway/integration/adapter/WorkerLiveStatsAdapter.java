package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.integration.integration.port.WorkerLiveStatsPort;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.worker.entity.Worker;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class WorkerLiveStatsAdapter implements WorkerLiveStatsPort {

  private final WorkerSessionRegistry registry;
  private final WorkerRepository workerRepository;

  @Override
  public LiveStats liveStats(String serviceId) {

    Map<String, Worker> registeredWorkers =
        workerRepository.findActiveWorkers().stream()
            .collect(
                java.util.stream.Collectors.toUnmodifiableMap(
                    Worker::workerId, worker -> worker, (left, right) -> right));

    List<WorkerSession> sessions = registry.findByServiceId(serviceId);

    int totalCapacity = sessions.stream().mapToInt(WorkerSession::getMaxJobsActive).sum();
    int totalInFlight = sessions.stream().mapToInt(s -> s.getInFlightJobs().get()).sum();

    List<WorkerStats> workers =
        sessions.stream()
            .map(
                session -> {
                  Worker registered = registeredWorkers.get(session.getWorkerId());

                  Map<String, Object> metadata =
                      registered == null ? Map.of() : registered.metadata();

                  return new WorkerStats(
                      session.getWorkerId(),
                      session.getMaxJobsActive(),
                      session.getInFlightJobs().get(),
                      session.inFlightByTopicSnapshot(),
                      List.copyOf(session.getGrantedTopics()),
                      Instant.ofEpochMilli(session.getLastHeartbeatAt().get()),
                      metadataString(metadata, "version"),
                      metadataString(metadata, "zone"),
                      registered == null ? null : registered.registeredAt());
                })
            .toList();

    return new LiveStats(
        new CoreStats(sessions.size(), sessions.size(), totalCapacity, totalInFlight), workers);
  }

  private static String metadataString(Map<String, Object> metadata, String key) {
    if (metadata == null) {
      return null;
    }
    Object value = metadata.get(key);
    if (value == null) {
      return null;
    }
    String normalized = String.valueOf(value).trim();
    return normalized.isEmpty() ? null : normalized;
  }
}
