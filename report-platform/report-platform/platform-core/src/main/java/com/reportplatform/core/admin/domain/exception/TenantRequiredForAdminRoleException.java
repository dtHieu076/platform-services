package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.shared.domain.exception.ValidationException;

public class TenantRequiredForAdminRoleException extends RuntimeException implements ValidationException {
    private static final String CODE = "ADMIN_TENANT_REQUIRED";
    public TenantRequiredForAdminRoleException(AdminRole role) {
        super("tenantId is required for admin role: " + role);
    }
    @Override public String errorCode() { return CODE; }
}
