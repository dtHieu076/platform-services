package com.reportplatform.core.security.aspect;

import com.reportplatform.core.auditlog.application.command.RecordAuditCommand;
import com.reportplatform.core.auditlog.application.port.in.RecordAuditUseCase;
import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;
import com.reportplatform.core.security.exception.AccessForbiddenException;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.model.SecurityRole;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Kiểm tra quyền theo @RequireRole với PHÂN CẤP vai trò (fail-secure: deny-by-default).
 * Ghi audit ACCESS_FORBIDDEN khi từ chối (G5) — chạy ở @Before nên RecordAuditUseCase
 * (REQUIRED) mở transaction riêng và commit độc lập với request bị từ chối.
 */
@Slf4j
@Aspect
@Component
public class RoleCheckAspect {

    private final RecordAuditUseCase recordAuditUseCase;

    public RoleCheckAspect(RecordAuditUseCase recordAuditUseCase) {
        this.recordAuditUseCase = Objects.requireNonNull(recordAuditUseCase, "recordAuditUseCase");
    }

    @Before("@annotation(requireRole)")
    public void checkRole(RequireRole requireRole) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = (authentication == null) ? null : authentication.getPrincipal();

        SecurityRole required = requireRole.value();

        if (!(principal instanceof AuthenticatedAdmin admin)) {
            auditForbidden(null, "anonymous", required, "AUTH_003");
            throw new AccessForbiddenException(
                    "AUTH_003", "Access Denied: Administrative context required");
        }

        if (!satisfies(admin.role(), required)) {
            log.warn("Access Denied: user {} (role {}) needs {}",
                    admin.getUsername(), admin.role(), required);
            auditForbidden(admin.adminId(), admin.getUsername(), required, "AUTH_004");
            throw new AccessForbiddenException(
                    "AUTH_004", "Access Denied: role " + required + " privilege required");
        }
    }

    /** Phân cấp: SUPER_ADMIN ⊇ OPERATOR ⊇ AUDITOR. CONSUMER/PROVIDER tách biệt. */
    private boolean satisfies(SecurityRole userRole, SecurityRole requiredRole) {
        return impliedRoles(userRole).contains(requiredRole);
    }

    private Set<SecurityRole> impliedRoles(SecurityRole role) {
        return switch (role) {
            case SUPER_ADMIN -> EnumSet.of(SecurityRole.SUPER_ADMIN, SecurityRole.OPERATOR, SecurityRole.AUDITOR);
            case OPERATOR    -> EnumSet.of(SecurityRole.OPERATOR, SecurityRole.AUDITOR);
            case AUDITOR     -> EnumSet.of(SecurityRole.AUDITOR);
            case CONSUMER    -> EnumSet.of(SecurityRole.CONSUMER);
            case PROVIDER    -> EnumSet.of(SecurityRole.PROVIDER);
        };
    }

    private void auditForbidden(java.util.UUID actorId, String label, SecurityRole required, String code) {
        try {
            recordAuditUseCase.execute(new RecordAuditCommand(
                    actorId == null ? ActorType.SYSTEM : ActorType.ADMIN,
                    actorId,
                    label,
                    "ACCESS_FORBIDDEN",
                    AuditResult.FAILURE,
                    "ENDPOINT",
                    null,
                    code,
                    "{\"requiredRole\":\"" + required.name() + "\"}"
            ));
        } catch (RuntimeException ex) {
            // Không để lỗi ghi audit che mất 403 gốc; chỉ log.
            log.error("Failed to record ACCESS_FORBIDDEN audit", ex);
        }
    }
}
