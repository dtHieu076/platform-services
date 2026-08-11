package com.reportplatform.core.admin.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "admin_user")
@Getter
@Setter
@NoArgsConstructor
public class AdminJpaEntity extends BaseJpaEntity {
    @Column(name = "username", nullable = false, unique = true, length = 32)
    private String username;
    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;
    @Column(name = "role", nullable = false, length = 16)
    private String role;
    @Column(name = "tenant_id")
    private UUID tenantId;
    @Column(name = "status", nullable = false, length = 16)
    private String status;
    @Column(name = "failed_attempts", nullable = false)
    private Integer failedAttempts;
    @Column(name = "locked_until")
    private Instant lockedUntil; // nullable — US-01/BD-3
}
