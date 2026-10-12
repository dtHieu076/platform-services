package com.workflowplatform.core.integration.integration.adapter;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * In-memory buffer đếm số lần credential được sử dụng.
 *
 * <p>Tránh ghi DB mỗi request verify. {@link
 * com.workflowplatform.core.integration.worker.CredentialUsageFlushWorker} định kỳ drain và flush
 * xuống DB.
 */
@Component
public class CredentialUsageTracker {

  private final ConcurrentHashMap<UUID, Counter> buffer = new ConcurrentHashMap<>();

  public void recordUsage(UUID credentialId, Instant at, String ip) {
    if (credentialId == null || at == null) return;
    buffer.compute(
        credentialId,
        (k, existing) -> {
          if (existing == null) return new Counter(at, ip);
          existing.increment(at, ip);
          return existing;
        });
  }

  /** Snapshot toàn bộ buffer và reset counter về 0. Thread-safe. */
  public Map<UUID, Snapshot> drain() {
    Map<UUID, Snapshot> result = new HashMap<>();
    buffer.forEach(
        (key, counter) -> {
          Snapshot snapshot = counter.snapshotAndReset();
          if (snapshot.count() > 0L) {
            result.put(key, snapshot);
          }
        });
    return result;
  }

  public record Snapshot(long count, Instant lastAt, String lastIp) {}

  private static final class Counter {
    private final AtomicLong count = new AtomicLong(1L);
    private volatile Instant lastAt;
    private volatile String lastIp;

    Counter(Instant at, String ip) {
      this.lastAt = at;
      this.lastIp = ip;
    }

    void increment(Instant at, String ip) {
      count.incrementAndGet();
      this.lastAt = at;
      this.lastIp = ip;
    }

    Snapshot snapshotAndReset() {
      long c = count.getAndSet(0L);
      return new Snapshot(c, lastAt, lastIp);
    }
  }
}
