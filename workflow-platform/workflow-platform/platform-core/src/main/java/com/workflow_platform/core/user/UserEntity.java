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
@Table(name = "users")
public class UserEntity extends BaseEntity {
    private String email;
    private String displayName;
    private String authType;
    private String ssoSubject;
    private String passwordHash;
    private String status;
    private ZonedDateTime lastLoginAt;
    private int failedLoginCount;
    private ZonedDateTime lockedUntil;
    private UUID createdBy;
    private ZonedDateTime deletedAt;
}
