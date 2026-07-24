package com.reportplatform.core.auditlog.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * VO cho hành động audit. Convention: UPPER_SNAKE_CASE.
 * Ví dụ: TENANT_CREATED, ADMIN_LOGGED_IN, REPORT_JOB_SUBMITTED.
 */
public record AuditAction(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{2,63}$");

    public AuditAction {
        Objects.requireNonNull(value, "AuditAction value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "AuditAction invalid (must match [A-Z][A-Z0-9_]{2,63}): " + value);
        }
    }

    public static AuditAction of(String v) { return new AuditAction(v); }

    @Override
    public String toString() { return value; }
}
