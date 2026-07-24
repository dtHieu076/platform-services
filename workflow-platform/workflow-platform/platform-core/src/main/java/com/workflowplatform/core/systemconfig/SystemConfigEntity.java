package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * UC-41/42/43. config_group: infrastructure/engine/security/communication.
 * config_key whitelist â€” see 03-database-spec-v2.md Â§4.3 (zeebe.grpc.address, zeebe.oauth.*, ...).
 */
@Getter
@Setter
@Entity
@Table(name = "system_configs",
        uniqueConstraints = @jakarta.persistence.UniqueConstraint(
                columnNames = {"environment_id", "config_group", "config_key"}))
public class SystemConfigEntity extends BaseEntity {

    @Column(name = "environment_id")
    private UUID environmentId; // FK -> environments, NULL = global

    @Column(name = "config_group", nullable = false, length = 100)
    private String configGroup;

    @Column(name = "config_key", nullable = false, length = 255)
    private String configKey;

    @Column(name = "config_value", nullable = false, columnDefinition = "TEXT")
    private String configValue;

    @Column(name = "is_secret", nullable = false)
    private boolean isSecret = false;

    @Column(name = "version", nullable = false)
    private int version = 1;

    @Column(name = "previous_value", columnDefinition = "TEXT")
    private String previousValue;

    @Column(name = "updated_by")
    private UUID updatedBy; // FK -> users
}
