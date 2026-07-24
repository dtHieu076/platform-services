package com.reportplatform.core.security.aspect;

import com.reportplatform.core.security.exception.AccessForbiddenException;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.model.SecurityRole;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class RoleCheckAspect {

    @Before("@annotation(requireRole)")
    public void checkRole(RequireRole requireRole) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = (authentication == null) ? null : authentication.getPrincipal();

        if (!(principal instanceof AuthenticatedAdmin admin)) {
            throw new AccessForbiddenException(
                    "AUTH_003", "Access Denied: Administrative context required");
        }

        SecurityRole userRole = admin.role();
        SecurityRole requiredRole = requireRole.value();

        // SUPER_ADMIN bypass; các role khác fail trên endpoint yêu cầu SUPER_ADMIN.
        if (requiredRole == SecurityRole.SUPER_ADMIN && userRole != SecurityRole.SUPER_ADMIN) {
            log.warn("Access Denied: user {} attempted SUPER_ADMIN restricted method",
                    admin.getUsername());
            throw new AccessForbiddenException(
                    "AUTH_004", "Access Denied: SUPER_ADMIN role privilege required");
        }
    }
}