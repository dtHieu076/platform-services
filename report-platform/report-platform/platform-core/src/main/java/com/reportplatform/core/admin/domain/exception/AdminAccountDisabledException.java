package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.shared.domain.exception.ForbiddenException;

public class AdminAccountDisabledException extends RuntimeException implements ForbiddenException {
    private static final String CODE = "ADMIN_ACCOUNT_DISABLED";
    public AdminAccountDisabledException(AdminId id) { super("Admin account disabled: " + id); }
    @Override public String errorCode() { return CODE; }
}
