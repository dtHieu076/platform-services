package com.reportplatform.core.auditlog.infrastructure.security;

import com.reportplatform.core.auditlog.application.port.out.AuditActor;
import com.reportplatform.core.auditlog.application.port.out.CurrentActorProvider;
import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.model.AuthenticatedTenant;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Đọc actor hiện tại từ SecurityContextHolder (đồng bộ, cùng thread request).
 * §6 R9: adapter được phép chạm Spring Security. Không có @Component — wired @Bean.
 */
public final class SecurityContextActorProvider implements CurrentActorProvider {

    @Override
    public AuditActor currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return AuditActor.system();
        }
        Object principal = auth.getPrincipal();

        if (principal instanceof AuthenticatedAdmin admin) {
            return new AuditActor(ActorType.ADMIN, admin.adminId(), admin.getUsername());
        }
        if (principal instanceof AuthenticatedTenant tenant) {
            return new AuditActor(ActorType.TENANT, tenant.tenantId(), tenant.getUsername());
        }
        return AuditActor.system();
    }
}