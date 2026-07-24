package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.shared.domain.exception.ForbiddenException;

public class AdminAccountLockedException extends RuntimeException implements ForbiddenException {
    private static final String CODE = "ADMIN_ACCOUNT_LOCKED";
    public AdminAccountLockedException(AdminId id) { super("Admin account locked: " + id); }
    @Override public String errorCode() { return CODE; }
}
