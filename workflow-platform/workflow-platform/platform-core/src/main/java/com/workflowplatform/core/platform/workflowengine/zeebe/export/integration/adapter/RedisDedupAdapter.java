package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.shared.port.CachePort;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;

/** Redis-backed dedup với batch MGET + pipeline SET. */
public final class RedisDedupAdapter implements DedupPort {

  private static final Logger LOG = LoggerFactory.getLogger(RedisDedupAdapter.class);

  private static final String PREFIX = "zeebe:export:dedup:";
  private static final Duration DEFAULT_TTL = Duration.ofHours(96); // 4 ngày

  /** Ngưỡng log warning cho MGET (ms) — phát hiện cold-start/Redis chậm. */
  private static final long MGET_SLOW_THRESHOLD_MS = 200L;

  private final String clusterPrefix;

  private final CachePort cache;
  private final RedisTemplate<String, Object> redisTemplate;
  private final Duration ttl;

  public RedisDedupAdapter(CachePort cache) {
    this(cache, null, DEFAULT_TTL, "");
  }

  public RedisDedupAdapter(CachePort cache, RedisTemplate<String, Object> redisTemplate) {
    this(cache, redisTemplate, DEFAULT_TTL, "");
  }

  public RedisDedupAdapter(
      CachePort cache, RedisTemplate<String, Object> redisTemplate, Duration ttl) {
    this(cache, redisTemplate, ttl, "");
  }

  public RedisDedupAdapter(
      CachePort cache,
      RedisTemplate<String, Object> redisTemplate,
      Duration ttl,
      String clusterPrefix) {
    this.cache = Objects.requireNonNull(cache, "cache");
    this.redisTemplate = redisTemplate;
    this.ttl = Objects.requireNonNull(ttl, "ttl");
    this.clusterPrefix = clusterPrefix == null ? "" : clusterPrefix;
  }

  // ============================================================
  // WARMUP — tránh cold-start penalty cho MGET đầu tiên
  // ============================================================

  @PostConstruct
  void warmup() {
    if (redisTemplate == null) {
      return;
    }
    try {
      long start = System.nanoTime();
      redisTemplate.opsForValue().get(PREFIX + "__warmup__");
      long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
      LOG.info("redis_dedup_warmed_up elapsedMs={}", elapsedMs);
    } catch (RuntimeException e) {
      LOG.warn("redis_dedup_warmup_failed error={}", e.getMessage());
    }
  }

  // ============================================================
  // SINGLE
  // ============================================================

  @Override
  public boolean alreadyProcessed(ZeebeExportedRecord record) {
    if (record == null) {
      return false;
    }
    return cache.get(buildKey(record.dedupKey()), String.class).isPresent();
  }

  @Override
  public void markProcessed(ZeebeExportedRecord record) {
    if (record == null) {
      return;
    }
    cache.put(buildKey(record.dedupKey()), "1", ttl);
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
      redisKeys.add(buildKey(k));
    }

    List<Object> values;
    long startNanos = System.nanoTime();
    try {
      values = redisTemplate.opsForValue().multiGet(redisKeys);
    } catch (RuntimeException e) {
      // ✅ Log khi fallback — trước đây im lặng, khiến cold-start khó phát hiện
      long ms = (System.nanoTime() - startNanos) / 1_000_000L;
      LOG.warn(
          "dedup_mget_failed_fallback keys={} elapsedMs={} error={}",
          redisKeys.size(),
          ms,
          e.getMessage());
      return filterSequential(dedupKeys);
    }

    long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
    if (elapsedMs > MGET_SLOW_THRESHOLD_MS) {
      LOG.warn("dedup_mget_slow keys={} elapsedMs={}", redisKeys.size(), elapsedMs);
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
                  byte[] key = buildKey(r.dedupKey()).getBytes(StandardCharsets.UTF_8);
                  byte[] value = "1".getBytes(StandardCharsets.UTF_8);
                  connection.setEx(key, ttlSeconds, value);
                }
                return null;
              });
    } catch (RuntimeException e) {
      LOG.warn("dedup_pipeline_failed_fallback keys={} error={}", records.size(), e.getMessage());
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
      if (cache.get(buildKey(k), String.class).isPresent()) {
        seen.add(k);
      }
    }
    return seen;
  }

  private String buildKey(String dedupKey) {
    return clusterPrefix.isEmpty() ? PREFIX + dedupKey : PREFIX + clusterPrefix + ":" + dedupKey;
  }
}
