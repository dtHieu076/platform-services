package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** UC-44. Isolates data between dev / staging / production. */
@Getter
@Setter
@Entity
@Table(name = "environments")
public class EnvironmentEntity extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_production", nullable = false)
    private boolean isProduction = false;
}
