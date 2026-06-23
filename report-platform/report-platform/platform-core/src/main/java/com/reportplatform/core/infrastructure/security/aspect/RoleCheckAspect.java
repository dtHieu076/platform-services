package com.reportplatform.core.infrastructure.security.aspect;

import com.reportplatform.core.admin.AdminUserEntity;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.security.model.AuthenticatedAdmin;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class RoleCheckAspect {

    @Before("@annotation(requireRole)")
    public void checkRole(RequireRole requireRole) {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (!(principal instanceof AuthenticatedAdmin)) {
            throw new BusinessException(
                    "AUTH_003",
                    "Access Denied: Administrative context required",
                    HttpStatus.FORBIDDEN);
        }

        AdminUserEntity admin = ((AuthenticatedAdmin) principal).getAdmin();
        AdminUserEntity.AdminRole userRole = admin.getRole();
        AdminUserEntity.AdminRole requiredRole = requireRole.value();

        // Enforce basic hierarchy rule: SUPER_ADMIN bypasses all; OPERATOR fails on
        // SUPER_ADMIN required endpoints.
        if (requiredRole == AdminUserEntity.AdminRole.SUPER_ADMIN
                && userRole != AdminUserEntity.AdminRole.SUPER_ADMIN) {
            log.warn("Access Denied: Operator user {} attempted to execute SUPER_ADMIN restricted method",
                    admin.getUsername());
            throw new BusinessException(
                    "AUTH_004",
                    "Access Denied: SUPER_ADMIN role privilege required",
                    HttpStatus.FORBIDDEN);
        }
    }
}
