package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.shared.port.CachePort;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Redis-backed dedup với batch MGET + pipeline SET.
 *
 * <p><b>Khác biệt so với bản cũ:</b>
 *
 * <ul>
 *   <li>{@code filterAlreadyProcessed} dùng 1 lệnh MGET thay vì N lệnh GET.
 *   <li>{@code markProcessedBatch} dùng pipeline thay vì N lệnh SET.
 *   <li>Với batch 100: giảm từ 200 round-trips xuống 2.
 * </ul>
 *
 * <p><b>Fallback:</b> nếu {@code redisTemplate} null (chỉ có CachePort), fallback sang tuần tự.
 *
 * <p><b>TTL:</b> phải dài hơn WAL retention ít nhất 24h — tránh trường hợp record được replay từ
 * WAL sau khi dedup key đã hết hạn, dẫn tới apply trùng (dù handler idempotent, vẫn tốn tài
 * nguyên).
 */
public final class RedisDedupAdapter implements DedupPort {

  private static final String PREFIX = "zeebe:export:dedup:";
  private static final Duration DEFAULT_TTL = Duration.ofHours(96); // 4 ngày

  private final CachePort cache;
  private final RedisTemplate<String, Object> redisTemplate;
  private final Duration ttl;

  // ============================================================
  // CONSTRUCTORS
  // ============================================================

  /** Fallback constructor — dùng default TTL 96h. */
  public RedisDedupAdapter(CachePort cache) {
    this(cache, null, DEFAULT_TTL);
  }

  /** Fallback constructor — có RedisTemplate nhưng không có custom TTL. */
  public RedisDedupAdapter(CachePort cache, RedisTemplate<String, Object> redisTemplate) {
    this(cache, redisTemplate, DEFAULT_TTL);
  }

  /** Full constructor — dùng khi cần TTL đồng bộ với WalConfig. */
  public RedisDedupAdapter(
      CachePort cache, RedisTemplate<String, Object> redisTemplate, Duration ttl) {
    this.cache = Objects.requireNonNull(cache, "cache");
    this.redisTemplate = redisTemplate;
    this.ttl = Objects.requireNonNull(ttl, "ttl");
  }

  // ============================================================
  // SINGLE
  // ============================================================

  @Override
  public boolean alreadyProcessed(ZeebeExportedRecord record) {
    if (record == null) {
      return false;
    }
    return cache.get(PREFIX + record.dedupKey(), String.class).isPresent();
  }

  @Override
  public void markProcessed(ZeebeExportedRecord record) {
    if (record == null) {
      return;
    }
    cache.put(PREFIX + record.dedupKey(), "1", ttl);
  }

  // ============================================================
  // BATCH
  // ============================================================

  @Override
  public Set<String> filterAlreadyProcessed(List<String> dedupKeys) {
    if (dedupKeys == null || dedupKeys.isEmpty()) {
      return Set.of();
    }
    if (redisTemplate == null) {
      return filterSequential(dedupKeys);
    }

    List<String> redisKeys = new ArrayList<>(dedupKeys.size());
    for (String k : dedupKeys) {
      redisKeys.add(PREFIX + k);
    }

    List<Object> values;
    try {
      values = redisTemplate.opsForValue().multiGet(redisKeys);
    } catch (RuntimeException e) {
      // Fallback nếu Redis lỗi
      return filterSequential(dedupKeys);
    }

    if (values == null) {
      return Set.of();
    }

    Set<String> seen = new HashSet<>();
    for (int i = 0; i < values.size(); i++) {
      if (values.get(i) != null) {
        seen.add(dedupKeys.get(i));
      }
    }
    return seen;
  }

  @Override
  public void markProcessedBatch(List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) {
      return;
    }
    if (redisTemplate == null) {
      for (ZeebeExportedRecord r : records) {
        markProcessed(r);
      }
      return;
    }

    long ttlSeconds = ttl.getSeconds();
    try {
      redisTemplate.executePipelined(
          (RedisCallback<Object>)
              connection -> {
                for (ZeebeExportedRecord r : records) {
                  byte[] key = (PREFIX + r.dedupKey()).getBytes(StandardCharsets.UTF_8);
                  byte[] value = "1".getBytes(StandardCharsets.UTF_8);
                  connection.setEx(key, ttlSeconds, value);
                }
                return null;
              });
    } catch (RuntimeException e) {
      // Fallback
      for (ZeebeExportedRecord r : records) {
        markProcessed(r);
      }
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Set<String> filterSequential(List<String> dedupKeys) {
    Set<String> seen = new HashSet<>();
    for (String k : dedupKeys) {
      if (cache.get(PREFIX + k, String.class).isPresent()) {
        seen.add(k);
      }
    }
    return seen;
  }
}
