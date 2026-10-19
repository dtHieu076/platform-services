package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Dedup 2 tầng: L1 = Caffeine in-process, L2 = Redis (kế thừa {@link RedisDedupAdapter}).
 *
 * <p><b>Chiến lược đọc:</b> hỏi L1 trước; chỉ key nào miss L1 mới gọi L2 (batch MGET). Kết quả L2
 * được populate vào L1 để lần sau không cần gọi lại.
 *
 * <p><b>Chiến lược ghi:</b> mark L1 ngay (in-process, ~ns) rồi mới mark L2 (Redis pipeline). Nếu
 * crash giữa 2 bước, L1 mất → lần sau check lại L2, không hại gì.
 *
 * <p><b>An toàn:</b> L1 KHÔNG phải nguồn sự thật. Nếu L1 bị evict, quyết định dedup vẫn đúng nhờ
 * L2. Đây là cache thuần túy.
 */
public final class LayeredDedupAdapter implements DedupPort {

  private static final long DEFAULT_MAX_SIZE = 100_000L;
  private static final Duration DEFAULT_L1_TTL = Duration.ofMinutes(30);

  private final Cache<String, Boolean> l1;
  private final DedupPort l2;

  private final AtomicLong l1Hits = new AtomicLong();
  private final AtomicLong l1Misses = new AtomicLong();

  public LayeredDedupAdapter(DedupPort l2) {
    this(l2, DEFAULT_MAX_SIZE, DEFAULT_L1_TTL);
  }

  public LayeredDedupAdapter(DedupPort l2, long maxSize, Duration ttl) {
    this.l2 = Objects.requireNonNull(l2, "l2");
    this.l1 =
        Caffeine.newBuilder()
            .maximumSize(maxSize > 0 ? maxSize : DEFAULT_MAX_SIZE)
            .expireAfterWrite(ttl != null ? ttl : DEFAULT_L1_TTL)
            .build();
  }

  // ============================================================
  // SINGLE
  // ============================================================

  @Override
  public boolean alreadyProcessed(ZeebeExportedRecord record) {
    if (record == null) return false;
    String key = record.dedupKey();
    if (l1.getIfPresent(key) != null) {
      l1Hits.incrementAndGet();
      return true;
    }
    l1Misses.incrementAndGet();
    boolean hit = l2.alreadyProcessed(record);
    if (hit) l1.put(key, Boolean.TRUE);
    return hit;
  }

  @Override
  public void markProcessed(ZeebeExportedRecord record) {
    if (record == null) return;
    l1.put(record.dedupKey(), Boolean.TRUE);
    l2.markProcessed(record);
  }

  // ============================================================
  // BATCH
  // ============================================================

  @Override
  public Set<String> filterAlreadyProcessed(List<String> dedupKeys) {
    if (dedupKeys == null || dedupKeys.isEmpty()) return Set.of();

    Set<String> seen = new HashSet<>();
    List<String> missedInL1 = new ArrayList<>();

    for (String k : dedupKeys) {
      if (l1.getIfPresent(k) != null) {
        seen.add(k);
        l1Hits.incrementAndGet();
      } else {
        missedInL1.add(k);
        l1Misses.incrementAndGet();
      }
    }

    if (!missedInL1.isEmpty()) {
      Set<String> seenInL2 = l2.filterAlreadyProcessed(missedInL1);
      for (String k : seenInL2) {
        l1.put(k, Boolean.TRUE);
        seen.add(k);
      }
    }
    return seen;
  }

  @Override
  public void markProcessedBatch(List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;
    for (ZeebeExportedRecord r : records) {
      l1.put(r.dedupKey(), Boolean.TRUE);
    }
    l2.markProcessedBatch(records);
  }

  // ============================================================
  // STATS
  // ============================================================

  public long l1HitCount() {
    return l1Hits.get();
  }

  public long l1MissCount() {
    return l1Misses.get();
  }

  public double l1HitRatio() {
    long h = l1Hits.get();
    long m = l1Misses.get();
    long total = h + m;
    return total == 0 ? 0.0 : (double) h / total;
  }

  public long l1EstimatedSize() {
    return l1.estimatedSize();
  }
}
