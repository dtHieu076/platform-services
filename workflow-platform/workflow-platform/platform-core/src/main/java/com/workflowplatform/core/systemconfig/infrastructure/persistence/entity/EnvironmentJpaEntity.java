package com.workflowplatform.core.systemconfig.infrastructure.persistence.entity;

import com.workflowplatform.core.platform.persistence.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "environments")
public class EnvironmentJpaEntity extends BaseEntity {
    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;
    @Column(name = "display_name", nullable = false)
    private String displayName;
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    @Column(name = "is_production", nullable = false)
    private boolean production;
}
