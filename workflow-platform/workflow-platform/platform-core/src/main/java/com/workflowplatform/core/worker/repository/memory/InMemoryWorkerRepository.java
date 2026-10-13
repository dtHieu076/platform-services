package com.workflowplatform.core.worker.repository.memory;

import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.worker.entity.Worker;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    name = "worker.registry.provider",
    havingValue = "memory",
    matchIfMissing = true)
public class InMemoryWorkerRepository implements WorkerRepository {

  private final ConcurrentMap<String, LeasedWorker> entries = new ConcurrentHashMap<>();
  private final ClockPort clock;
  private final Duration leaseTtl;

  public InMemoryWorkerRepository(
      ClockPort clock, @Value("${worker.registry.lease-ttl:60s}") Duration leaseTtl) {
    this.clock = Objects.requireNonNull(clock, "clock");
    this.leaseTtl = requirePositive(leaseTtl);
  }

  // ============================================================
  // 1. REGISTER
  // ============================================================

  @Override
  public Worker register(Worker worker) {
    entries.put(worker.workerId(), new LeasedWorker(worker, expiresAt()));
    return worker;
  }

  // ============================================================
  // 2. FIND ACTIVE BY ID
  // ============================================================

  @Override
  public Optional<Worker> findActiveById(String workerId) {
    LeasedWorker leased = entries.get(workerId);
    if (leased == null) {
      return Optional.empty();
    }
    if (expired(leased)) {
      entries.remove(workerId, leased);
      return Optional.empty();
    }
    return Optional.of(leased.worker());
  }

  // ============================================================
  // 3. REFRESH HEARTBEAT
  // ============================================================

  @Override
  public Optional<Worker> refreshHeartbeat(
      String workerId,
      UUID serviceId,
      UUID environmentId,
      Map<String, Object> metadata,
      Instant heartbeatAt) {

    AtomicReference<Worker> result = new AtomicReference<>();

    entries.compute(
        workerId,
        (key, current) -> {
          if (current == null || expired(current)) {
            return null;
          }

          Worker existing = current.worker();

          if (!existing.serviceId().equals(serviceId)
              || !existing.environmentId().equals(environmentId)) {
            throw new IllegalStateException("WORKER_OWNER_MISMATCH");
          }

          Worker refreshed = existing.mergeMetadata(metadata).heartbeatAt(heartbeatAt);
          result.set(refreshed);
          return new LeasedWorker(refreshed, expiresAt());
        });

    return Optional.ofNullable(result.get());
  }

  // ============================================================
  // 4. FIND ACTIVE WORKERS
  // ============================================================

  @Override
  public List<Worker> findActiveWorkers() {
    List<Worker> workers = new ArrayList<>();
    entries.forEach(
        (key, value) -> {
          if (expired(value)) {
            entries.remove(key, value);
          } else if (value.worker().isLive()) {
            workers.add(value.worker());
          }
        });
    return List.copyOf(workers);
  }

  @Override
  public void remove(String workerId) {
    if (workerId == null || workerId.isBlank()) return;
    entries.remove(workerId);
  }

  @Override
  public void markDisconnected(String workerId, Instant at) {
    if (workerId == null || workerId.isBlank() || at == null) return;
    entries.computeIfPresent(
        workerId,
        (key, current) ->
            new LeasedWorker(current.worker().markDisconnected(at), current.expiresAt()));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Instant expiresAt() {
    return clock.now().plus(leaseTtl);
  }

  private boolean expired(LeasedWorker leased) {
    return !leased.expiresAt().isAfter(clock.now());
  }

  private static Duration requirePositive(Duration value) {
    if (value == null || value.isZero() || value.isNegative()) {
      throw new IllegalArgumentException("WORKER_LEASE_TTL_MUST_BE_POSITIVE");
    }
    return value;
  }

  private record LeasedWorker(Worker worker, Instant expiresAt) {}
}
