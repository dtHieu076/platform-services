package com.workflow_platform.core.user;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "user_roles")
public class UserRoleEntity extends BaseEntity {
    private UUID userId;
    private UUID roleId;
    private UUID grantedBy;
    private ZonedDateTime grantedAt;
    private ZonedDateTime revokedAt;
}
