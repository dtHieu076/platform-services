package com.reportplatform.core.sharepermission.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "share_permission",
        indexes = {
                @Index(name = "idx_share_owner", columnList = "owner_tenant_id"),
                @Index(name = "idx_share_grantee", columnList = "grantee_tenant_id"),
                @Index(name = "idx_share_definition", columnList = "definition_id"),
                @Index(name = "idx_share_grantee_def_status",
                        columnList = "grantee_tenant_id,definition_id,status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class SharePermissionJpaEntity extends BaseJpaEntity {

    @Column(name = "owner_tenant_id", nullable = false)
    private UUID ownerTenantId;

    @Column(name = "grantee_tenant_id", nullable = false)
    private UUID granteeTenantId;

    @Column(name = "definition_id", nullable = false)
    private UUID definitionId;

    @Column(name = "permission_type", nullable = false, length = 16)
    private String permissionType;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;   // US-14: nullable — null = vô thời hạn
}
