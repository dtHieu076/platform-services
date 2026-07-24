package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.shared.domain.exception.UnauthorizedException;

public class InvalidAdminCredentialsException extends RuntimeException implements UnauthorizedException {
    private static final String CODE = "ADMIN_INVALID_CREDENTIALS";
    public InvalidAdminCredentialsException() { super("Invalid username or password"); }
    @Override public String errorCode() { return CODE; }
}
