package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.RedisDedupAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalConfig;
import com.workflowplatform.core.shared.port.CachePort;

import java.time.Duration;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Cấu hình DedupPort.
 *
 * <p>Các bean khác (HandlerRegistry, DispatcherPort, DeadLetterPort) đã được chuyển sang {@link
 * com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.PipelineConfig}.
 */
@Configuration
public class DispatcherConfig {

  @Bean
DedupPort dedupPort(
    CachePort cache,
    ObjectProvider<RedisTemplate<String, Object>> redisTemplateProvider,
    WalConfig walConfig) {   // inject WalConfig
  RedisTemplate<String, Object> redisTemplate = redisTemplateProvider.getIfAvailable();
  // TTL dài hơn WAL retention ít nhất 24h — tránh replay trùng sau crash
  Duration ttl = Duration.ofHours(Math.max(24L, walConfig.retentionHours() + 24L));
  return new RedisDedupAdapter(cache, redisTemplate, ttl);
}
}
