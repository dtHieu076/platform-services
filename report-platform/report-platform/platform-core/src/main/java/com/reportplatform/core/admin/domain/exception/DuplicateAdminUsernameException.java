package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class DuplicateAdminUsernameException extends RuntimeException implements ConflictException {
    private static final String CODE = "ADMIN_USERNAME_DUPLICATED";
    public DuplicateAdminUsernameException(Username u) { super("Admin username already exists: " + u); }
    @Override public String errorCode() { return CODE; }
}
