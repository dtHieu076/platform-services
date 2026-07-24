package com.reportplatform.core.tenant.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * VO cho tenantCode. Unique toàn hệ thống.
 * Ràng buộc: 3–32 ký tự, chữ thường/số/gạch ngang; phải bắt đầu bằng chữ.
 */
public record TenantCode(String value) implements ValueObject {

    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9-]{2,31}$");

    public TenantCode {
        Objects.requireNonNull(value, "TenantCode value must not be null");
        if (!PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "TenantCode invalid (must match [a-z][a-z0-9-]{2,31}): " + value);
        }
    }

    public static TenantCode of(String value) {
        return new TenantCode(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
