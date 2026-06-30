package com.workflow_platform.core.user;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "roles")
public class RoleEntity extends BaseEntity {
    private String name;
    private String displayName;
    private String description;
    private boolean isSystemRole;
}
