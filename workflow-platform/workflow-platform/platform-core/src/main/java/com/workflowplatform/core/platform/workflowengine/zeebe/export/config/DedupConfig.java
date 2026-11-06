package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeClusterIdentity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.LayeredDedupAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.RedisDedupAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.config.WalConfig;
import com.workflowplatform.core.shared.port.CachePort;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
public class DedupConfig {

  private static final Logger LOG = LoggerFactory.getLogger(DedupConfig.class);
  private static final String DEDUP_PREFIX = "zeebe:export:dedup:";

  /** Giữ context để scheduled keep-alive dùng lại. */
  private final AtomicReference<WarmupContext> warmupContext = new AtomicReference<>();

  @Bean
  DedupPort dedupPort(
      CachePort cache,
      ObjectProvider<RedisTemplate<String, Object>> redisTemplateProvider,
      WalConfig walConfig,
      ZeebeClusterIdentity clusterIdentity) {

    RedisTemplate<String, Object> redisTemplate = redisTemplateProvider.getIfAvailable();
    Duration ttl = Duration.ofHours(Math.max(24L, walConfig.retentionHours() + 24L));

    RedisDedupAdapter redisLayer =
        new RedisDedupAdapter(cache, redisTemplate, ttl, clusterIdentity.clusterId());

    // Warmup NGAY — RedisDedupAdapter không phải Spring bean nên @PostConstruct
    // trên nó không được gọi. Truyền đủ ttl cho cả 3 path.
    String prefix = resolvePrefix(clusterIdentity.clusterId());
    warmupRedis(redisTemplate, prefix, ttl);

    // Lưu context cho scheduled keep-alive
    warmupContext.set(new WarmupContext(redisTemplate, prefix));

    return new LayeredDedupAdapter(redisLayer, 100_000L, Duration.ofMinutes(30));
  }

  /**
   * Keep-alive: ping Redis mỗi 30s để tránh connection idle → MGET cold ~1s khi user quay lại bấm
   * POST sau vài phút không hoạt động.
   */
  @Scheduled(fixedDelayString = "${platform.zeebe-export.dedup.keepalive-ms:30000}")
  void keepAlive() {
    WarmupContext ctx = warmupContext.get();
    if (ctx == null || ctx.redisTemplate() == null) {
      return;
    }
    try {
      ctx.redisTemplate().opsForValue().get(ctx.prefix() + "__keepalive__");
    } catch (RuntimeException e) {
      LOG.debug("dedup_keepalive_failed error={}", e.getMessage());
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static String resolvePrefix(String clusterId) {
    return (clusterId == null || clusterId.isBlank())
        ? DEDUP_PREFIX
        : DEDUP_PREFIX + clusterId + ":";
  }

  /**
   * Warmup cả 3 code path khác nhau của RedisTemplate:
   *
   * <ul>
   *   <li>{@code get} — dùng bởi {@code alreadyProcessed()}
   *   <li>{@code multiGet} — dùng bởi {@code filterAlreadyProcessed()} (khác code path,
   *       buffer/connection dùng riêng)
   *   <li>{@code set with TTL} — dùng bởi {@code markProcessedBatch()} (pipeline SET)
   * </ul>
   */
  private void warmupRedis(
      RedisTemplate<String, Object> redisTemplate, String prefix, Duration ttl) {
    if (redisTemplate == null) {
      LOG.warn("redis_dedup_warmup_skipped reason=no_redis_template");
      return;
    }
    try {
      long start = System.nanoTime();

      // 1. Warm single GET
      redisTemplate.opsForValue().get(prefix + "__warmup__");

      // 2. Warm multiGet — shape giống batch thật (10 keys)
      List<String> warmKeys = new ArrayList<>(10);
      for (int i = 0; i < 10; i++) {
        warmKeys.add(prefix + "__warmup_" + i + "__");
      }
      redisTemplate.opsForValue().multiGet(warmKeys);

      // 3. Warm pipeline SET — có ttl
      redisTemplate.opsForValue().set(prefix + "__warmup_pipeline__", "1", ttl);

      long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
      LOG.info("redis_dedup_warmed_up elapsedMs={} paths=get,multiGet,set", elapsedMs);
    } catch (RuntimeException e) {
      LOG.warn("redis_dedup_warmup_failed error={}", e.getMessage());
    }
  }

  private record WarmupContext(RedisTemplate<String, Object> redisTemplate, String prefix) {}
}
