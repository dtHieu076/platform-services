package com.reportplatform.core.sharepermission.infrastructure.persistence.mapper;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;
import com.reportplatform.core.sharepermission.infrastructure.persistence.entity.SharePermissionJpaEntity;

public final class SharePermissionJpaMapper {
    private SharePermissionJpaMapper() {}

    public static SharePermissionJpaEntity toJpa(SharePermission p) {
        SharePermissionJpaEntity e = new SharePermissionJpaEntity();
        e.setId(p.id().value());
        e.setOwnerTenantId(p.ownerTenantId().value());
        e.setGranteeTenantId(p.granteeTenantId().value());
        e.setDefinitionId(p.definitionId());
        e.setPermissionType(p.permissionType().name());
        e.setStatus(p.status().name());
        e.setGrantedAt(p.grantedAt());
        e.setRevokedAt(p.revokedAt());
        e.setExpiresAt(p.expiresAt());
        return e;
    }

    public static SharePermission toDomain(SharePermissionJpaEntity e) {
        return SharePermission.reconstitute(
                SharePermissionId.of(e.getId()),
                TenantId.of(e.getOwnerTenantId()),
                TenantId.of(e.getGranteeTenantId()),
                e.getDefinitionId(),
                PermissionType.valueOf(e.getPermissionType()),
                PermissionStatus.valueOf(e.getStatus()),
                e.getGrantedAt(),
                e.getRevokedAt(),
                e.getExpiresAt()
        );
    }
}
