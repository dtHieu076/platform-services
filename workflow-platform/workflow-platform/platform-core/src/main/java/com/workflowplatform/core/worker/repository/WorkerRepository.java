package com.workflowplatform.core.worker.repository;

import com.workflowplatform.core.worker.entity.Worker;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository trừu tượng cho state của Worker.
 *
 * <p>Khác với các repository JPA khác — worker là in-memory state, không persist vào DB. Impl chọn
 * theo property {@code worker.registry.provider: memory | redis}.
 */
public interface WorkerRepository {

  Worker register(Worker worker);

  Optional<Worker> findActiveById(String workerId);

  Optional<Worker> refreshHeartbeat(
      String workerId,
      UUID serviceId,
      UUID environmentId,
      Map<String, Object> metadata,
      Instant heartbeatAt);

  List<Worker> findActiveWorkers();

  void remove(String workerId);

  void markDisconnected(String workerId, Instant at);
}
