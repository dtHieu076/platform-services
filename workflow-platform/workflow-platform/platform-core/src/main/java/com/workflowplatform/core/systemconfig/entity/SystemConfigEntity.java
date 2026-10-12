package com.workflowplatform.core.systemconfig.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "system_configs",
    uniqueConstraints =
        @UniqueConstraint(columnNames = {"environment_id", "config_group", "config_key"}))
@Getter
@Setter
@NoArgsConstructor
public class SystemConfigEntity {

  @Id private UUID id;

  @Column(name = "environment_id")
  private UUID environmentId;

  @Column(name = "config_group", nullable = false, length = 100)
  private String configGroup;

  @Column(name = "config_key", nullable = false, length = 255)
  private String configKey;

  @Column(name = "config_value", nullable = false, columnDefinition = "TEXT")
  private String configValue;

  @Column(name = "is_secret", nullable = false)
  private boolean secret;

  @Column(name = "version", nullable = false)
  private int version = 1;

  @Column(name = "previous_value", columnDefinition = "TEXT")
  private String previousValue;

  @Column(name = "updated_by")
  private UUID updatedBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static SystemConfigEntity createEmpty(UUID environmentId, String group, String key) {

    Objects.requireNonNull(group, "group");
    Objects.requireNonNull(key, "key");

    SystemConfigEntity entity = new SystemConfigEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setConfigGroup(group);
    entity.setConfigKey(key);
    entity.setConfigValue("");
    entity.setSecret(false);
    entity.setVersion(1);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /**
   * Cập nhật giá trị config — tự động version bump và giữ previous value.
   *
   * @param nextValue giá trị mới (non-null, có thể blank?)
   * @param secret có phải secret không
   * @param actorId người cập nhật
   * @param changedAt thời điểm cập nhật
   */
  public void changeValue(String nextValue, boolean secret, UUID actorId, Instant changedAt) {

    Objects.requireNonNull(nextValue, "nextValue");
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(changedAt, "changedAt");

    // previous = current (nếu current non-empty)
    this.previousValue =
        (this.configValue == null || this.configValue.isBlank()) ? null : this.configValue;
    this.configValue = nextValue;
    this.secret = secret;
    this.version = this.version + 1;
    this.updatedBy = actorId;
  }

  /** Mask giá trị secret khi trả về client. */
  public String maskedValue(boolean includeSecrets) {
    if (!this.secret || includeSecrets) {
      return this.configValue;
    }
    return "******";
  }
}
