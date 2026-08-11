package com.reportplatform.core.security.tenant;

import com.reportplatform.core.security.exception.AccessForbiddenException;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.model.SecurityRole;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class AdminTenantScopeResolver {
    public UUID resolve(AuthenticatedAdmin admin, UUID superAdminTenantId) {
        if (admin.role() == SecurityRole.SUPER_ADMIN) {
            if (superAdminTenantId == null) {
                throw new AccessForbiddenException("AUTH_004",
                        "X-Tenant-Id is required for SUPER_ADMIN tenant-scoped access");
            }
            return superAdminTenantId;
        }
        if (superAdminTenantId != null) {
            throw new AccessForbiddenException("AUTH_005",
                    "Tenant-scoped admin cannot override X-Tenant-Id");
        }
        if (admin.tenantId() == null) {
            throw new AccessForbiddenException("AUTH_006", "Admin tenant scope is missing");
        }
        return admin.tenantId();
    }
}
