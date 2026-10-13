package com.workflowplatform.core.worker.repository.redis;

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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "worker.registry.provider", havingValue = "redis")
public class RedisWorkerRepository implements WorkerRepository {

  private static final long SCAN_COUNT = 100L;

  private final RedisTemplate<String, Object> redisTemplate;
  private final WorkerRegistryEntryMapper mapper;
  private final Duration leaseTtl;

  public RedisWorkerRepository(
      RedisTemplate<String, Object> redisTemplate,
      WorkerRegistryEntryMapper mapper,
      @Value("${worker.registry.lease-ttl:60s}") Duration leaseTtl) {
    this.redisTemplate = Objects.requireNonNull(redisTemplate, "redisTemplate");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
    this.leaseTtl = requirePositive(leaseTtl);
  }

  // ============================================================
  // 1. REGISTER
  // ============================================================

  @Override
  public Worker register(Worker worker) {
    redisTemplate
        .opsForValue()
        .set(WorkerRegistryKey.of(worker.workerId()), mapper.toEntry(worker), leaseTtl);
    return worker;
  }

  // ============================================================
  // 2. FIND ACTIVE BY ID
  // ============================================================

  @Override
  public Optional<Worker> findActiveById(String workerId) {
    Object raw = redisTemplate.opsForValue().get(WorkerRegistryKey.of(workerId));
    return raw instanceof WorkerRegistryEntry entry
        ? Optional.of(mapper.toDomain(entry))
        : Optional.empty();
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

    Optional<Worker> current = findActiveById(workerId);
    if (current.isEmpty()) {
      return Optional.empty();
    }

    Worker existing = current.get();

    if (!existing.serviceId().equals(serviceId)
        || !existing.environmentId().equals(environmentId)) {
      throw new IllegalStateException("WORKER_OWNER_MISMATCH");
    }

    Worker refreshed = existing.mergeMetadata(metadata).heartbeatAt(heartbeatAt);

    redisTemplate
        .opsForValue()
        .set(WorkerRegistryKey.of(workerId), mapper.toEntry(refreshed), leaseTtl);

    return Optional.of(refreshed);
  }

  // ============================================================
  // 4. FIND ACTIVE WORKERS
  // ============================================================
  @Override
  public List<Worker> findActiveWorkers() {
    List<Worker> workers = new ArrayList<>();
    ScanOptions options =
        ScanOptions.scanOptions().match(WorkerRegistryKey.pattern()).count(SCAN_COUNT).build();
    try (Cursor<String> cursor = redisTemplate.scan(options)) {
      while (cursor.hasNext()) {
        Object raw = redisTemplate.opsForValue().get(cursor.next());
        if (raw instanceof WorkerRegistryEntry entry) {
          Worker w = mapper.toDomain(entry);
          if (w.isLive()) {
            workers.add(w);
          }
        }
      }
    }
    return List.copyOf(workers);
  }

  @Override
  public void remove(String workerId) {
    if (workerId == null || workerId.isBlank()) return;
    redisTemplate.delete(WorkerRegistryKey.of(workerId));
  }

  @Override
  public void markDisconnected(String workerId, Instant at) {
    if (workerId == null || workerId.isBlank() || at == null) return;
    findActiveById(workerId)
        .ifPresent(
            w -> {
              Worker disconnected = w.markDisconnected(at);
              // Giữ nguyên TTL còn lại, chỉ update value
              Long remainingTtl = redisTemplate.getExpire(WorkerRegistryKey.of(workerId));
              if (remainingTtl != null && remainingTtl > 0) {
                redisTemplate
                    .opsForValue()
                    .set(
                        WorkerRegistryKey.of(workerId),
                        mapper.toEntry(disconnected),
                        Duration.ofSeconds(remainingTtl));
              } else {
                redisTemplate
                    .opsForValue()
                    .set(WorkerRegistryKey.of(workerId), mapper.toEntry(disconnected), leaseTtl);
              }
            });
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static Duration requirePositive(Duration value) {
    if (value == null || value.isZero() || value.isNegative()) {
      throw new IllegalArgumentException("WORKER_LEASE_TTL_MUST_BE_POSITIVE");
    }
    return value;
  }
}
