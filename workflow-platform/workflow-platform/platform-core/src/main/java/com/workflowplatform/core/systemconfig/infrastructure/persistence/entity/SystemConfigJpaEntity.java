package com.workflowplatform.core.systemconfig.infrastructure.persistence.entity;

import com.workflowplatform.core.platform.persistence.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
    name = "system_configs",
    uniqueConstraints =
        @jakarta.persistence.UniqueConstraint(
            columnNames = {"environment_id", "config_group", "config_key"}))
public class SystemConfigJpaEntity extends BaseEntity {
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
}
