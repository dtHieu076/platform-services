package com.reportplatform.core.admin.infrastructure.persistence.mapper;

import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import com.reportplatform.core.admin.domain.model.PasswordHash;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.admin.infrastructure.persistence.entity.AdminJpaEntity;
import com.reportplatform.core.shared.domain.vo.TenantId;

public final class AdminJpaMapper {
    private AdminJpaMapper() {}
    public static AdminJpaEntity toJpa(Admin a) {
        AdminJpaEntity e = new AdminJpaEntity();
        e.setId(a.id().value());
        e.setUsername(a.username().value());
        e.setDisplayName(a.displayName());
        e.setPasswordHash(a.passwordHash().value());
        e.setRole(a.role().name());
        e.setTenantId(a.tenantId() == null ? null : a.tenantId().value());
        e.setStatus(a.status().name());
        e.setFailedAttempts(a.failedAttempts());
        e.setLockedUntil(a.lockedUntil());
        return e;
    }
    public static Admin toDomain(AdminJpaEntity e) {
        return Admin.reconstitute(
                AdminId.of(e.getId()),
                Username.of(e.getUsername()),
                e.getDisplayName(),
                PasswordHash.of(e.getPasswordHash()),
                AdminRole.valueOf(e.getRole()),
                e.getTenantId() == null ? null : TenantId.of(e.getTenantId()),
                AdminStatus.valueOf(e.getStatus()),
                e.getFailedAttempts() == null ? 0 : e.getFailedAttempts(),
                e.getLockedUntil()
        );
    }
}
