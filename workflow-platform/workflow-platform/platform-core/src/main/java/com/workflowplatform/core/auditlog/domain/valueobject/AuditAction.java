package com.workflowplatform.core.auditlog.domain.valueobject;

import java.util.Locale;
import java.util.Objects;

/**
 * Value Object chuẩn hóa mã hành động kiểm toán (Ví dụ: auth.login_success, user.create, team.update...).
 */
public record AuditAction(String value) {

    public AuditAction {
        Objects.requireNonNull(value, "action must not be null");
        value = value.trim().toLowerCase(Locale.ROOT);
        if (value.isBlank()) {
            throw new IllegalArgumentException("AUDIT_ACTION_REQUIRED");
        }
    }

    public static AuditAction of(String value) {
        return new AuditAction(value);
    }
}