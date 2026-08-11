package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.shared.domain.exception.ForbiddenException;

public class AdminTenantAssignmentRequiredException extends RuntimeException implements ForbiddenException {
    private static final String CODE = "ADMIN_TENANT_ASSIGNMENT_REQUIRED";
    public AdminTenantAssignmentRequiredException(AdminId adminId) {
        super("Tenant assignment is required for admin: " + adminId);
    }
    @Override public String errorCode() { return CODE; }
}
