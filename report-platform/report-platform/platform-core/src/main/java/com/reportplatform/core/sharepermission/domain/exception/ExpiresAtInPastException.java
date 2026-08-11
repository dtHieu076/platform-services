package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-14 [BD-4]: chặn tạo quyền với expiresAt ở quá khứ → 400. */
public class ExpiresAtInPastException extends RuntimeException implements ValidationException {
    private static final String CODE = "SHARE_PERMISSION_EXPIRES_AT_IN_PAST";
    public ExpiresAtInPastException() { super("expiresAt phải ở tương lai (hoặc null = vô thời hạn)"); }
    @Override public String errorCode() { return CODE; }
}
