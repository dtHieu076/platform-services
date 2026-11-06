package com.workflowplatform.core.selfhealing.pipeline.agent.model;

import com.workflowplatform.core.selfhealing.domain.entity.LlmProviderConfigEntity;
import com.workflowplatform.core.selfhealing.repository.LlmProviderConfigRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LlmProviderResolver {

  private static final Duration TTL = Duration.ofSeconds(60);

  private final LlmProviderConfigRepository repo;
  private final Map<UUID, Cached> cache = new ConcurrentHashMap<>();

  public Optional<LlmProviderConfigEntity> findActive(UUID environmentId) {
    if (environmentId == null) return Optional.empty();
    Instant now = Instant.now();

    // 1. Kiểm tra cache trước — còn hạn 60s thì trả luôn, không chạm DB.
    Cached c = cache.get(environmentId);
    if (c != null && !now.isAfter(c.expiresAt())) {
      return Optional.ofNullable(c.config());
    }

    try {
      // 2. Cache miss → query DB tìm provider active+enabled;
      // cache cả null để env chưa cấu hình không bị query lại liên tục.
      LlmProviderConfigEntity active =
          repo.findFirstByEnvironmentIdAndActiveTrueAndDeletedAtIsNull(environmentId)
              .filter(LlmProviderConfigEntity::isEnabled)
              .orElse(null);
      cache.put(environmentId, new Cached(active, now.plus(TTL)));

      return Optional.ofNullable(active);
    } catch (RuntimeException ex) {
      // 4. DB lỗi tạm thời → dùng stale-while-error: trả config cũ trong cache thay vì fail toàn bộ
      // pipeline.
      log.warn("llm_provider_resolve_failed env={} error={}", environmentId, ex.getMessage());
      return c == null ? Optional.empty() : Optional.ofNullable(c.config());
    }
  }

  public void evict(UUID environmentId) {
    if (environmentId != null) cache.remove(environmentId);
  }

  public void evictAll() {
    cache.clear();
  }

  private record Cached(LlmProviderConfigEntity config, Instant expiresAt) {}
}
