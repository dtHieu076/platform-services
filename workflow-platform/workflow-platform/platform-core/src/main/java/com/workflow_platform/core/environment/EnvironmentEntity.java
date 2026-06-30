package com.workflow_platform.core.environment;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "environments")
public class EnvironmentEntity extends BaseEntity {
    private String name;
    private String displayName;
    private String description;
    private boolean isProduction;
}
