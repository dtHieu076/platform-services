package com.reportplatform.core.admin.infrastructure.security;

import com.reportplatform.core.admin.application.port.out.CurrentAdminProvider;
import com.reportplatform.core.security.exception.AccessForbiddenException;
import com.reportplatform.core.security.model.AuthenticatedAdmin;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Đọc adminId hiện tại từ SecurityContext. Endpoint gọi use case này luôn đứng
 * sau @RequireRole(SUPER_ADMIN) nên principal chắc chắn là AuthenticatedAdmin.
 */
public final class SecurityContextCurrentAdminProvider implements CurrentAdminProvider {

    @Override
    public UUID currentAdminId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Object principal = (auth == null) ? null : auth.getPrincipal();
        if (principal instanceof AuthenticatedAdmin admin) {
            return admin.adminId();
        }
        throw new AccessForbiddenException("AUTH_003", "Administrative context required");
    }
}
