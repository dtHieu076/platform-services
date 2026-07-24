package com.reportplatform.core.admin.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO cho password hash. KHÔNG chứa raw password.
 * Hashing thực hiện ở tầng infrastructure (BCrypt qua HashService).
 * Domain chỉ giữ giá trị hashed string.
 */
public record PasswordHash(String value) implements ValueObject {

    public PasswordHash {
        Objects.requireNonNull(value, "PasswordHash value must not be null");
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("PasswordHash length must be 1..255");
        }
    }

    public static PasswordHash of(String value) {
        return new PasswordHash(value);
    }

    @Override
    public String toString() { return "<hash>"; }
}
