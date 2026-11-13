package com.workflowplatform.core.selfhealing.domain.platform.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "llm_provider_configs")
@Getter
@Setter
@NoArgsConstructor
public class LlmProviderConfigEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  @Column(name = "provider", nullable = false, length = 50)
  private String provider;

  @Column(name = "base_url", length = 2048)
  private String baseUrl;

  @Column(name = "model", nullable = false, length = 128)
  private String model;

  @Column(name = "api_key_encrypted", columnDefinition = "TEXT")
  private String apiKeyEncrypted;

  @Column(name = "api_key_prefix", length = 32)
  private String apiKeyPrefix;

  @Column(name = "timeout_ms", nullable = false)
  private int timeoutMs;

  @Column(name = "temperature", nullable = false, precision = 3, scale = 2)
  private BigDecimal temperature;

  @Column(name = "max_tokens")
  private Integer maxTokens;

  @Column(name = "cache_enabled", nullable = false)
  private boolean cacheEnabled;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  @Column(name = "created_by")
  private UUID createdBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  public static LlmProviderConfigEntity create(
      UUID environmentId,
      String name,
      String provider,
      String baseUrl,
      String model,
      String apiKeyEncrypted,
      String apiKeyPrefix,
      Integer timeoutMs,
      BigDecimal temperature,
      Integer maxTokens,
      Boolean cacheEnabled,
      Boolean enabled,
      UUID createdBy,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(provider, "provider");
    Objects.requireNonNull(model, "model");

    LlmProviderConfigEntity e = new LlmProviderConfigEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(environmentId);
    e.setName(name.trim());
    e.setProvider(provider.trim().toLowerCase());
    e.setBaseUrl(baseUrl == null ? null : baseUrl.trim());
    e.setModel(model.trim());
    e.setApiKeyEncrypted(apiKeyEncrypted);
    e.setApiKeyPrefix(apiKeyPrefix);
    e.setTimeoutMs(timeoutMs == null || timeoutMs <= 0 ? 30_000 : timeoutMs);
    e.setTemperature(temperature == null ? new BigDecimal("0.20") : temperature);
    e.setMaxTokens(maxTokens);
    e.setCacheEnabled(cacheEnabled == null || cacheEnabled);
    e.setEnabled(enabled == null || enabled);
    e.setActive(false);
    e.setCreatedBy(createdBy);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void activate(Instant now) {
    this.active = true;
    this.updatedAt = now;
  }

  public void deactivate(Instant now) {
    this.active = false;
    this.updatedAt = now;
  }

  public void softDelete(Instant now) {
    this.deletedAt = now;
    this.active = false;
    this.updatedAt = now;
  }
}
