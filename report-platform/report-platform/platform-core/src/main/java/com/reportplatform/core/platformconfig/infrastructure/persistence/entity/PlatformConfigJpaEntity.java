package com.reportplatform.core.platformconfig.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "platform_config",
        uniqueConstraints = @UniqueConstraint(name = "uk_platform_config_key", columnNames = "config_key")
)
@Getter
@Setter
@NoArgsConstructor
public class PlatformConfigJpaEntity extends BaseJpaEntity {

    @Column(name = "config_key", nullable = false, length = 128)
    private String configKey;

    @Column(name = "config_value", nullable = false, length = 4000)
    private String configValue;

    @Column(name = "value_type", nullable = false, length = 16)
    private String valueType;

    @Column(name = "description", length = 500)
    private String description;
}
