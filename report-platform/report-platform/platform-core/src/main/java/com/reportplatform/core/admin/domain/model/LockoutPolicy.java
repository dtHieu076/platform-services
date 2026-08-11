package com.reportplatform.core.admin.domain.model;

import java.time.Duration;
import java.util.Objects;

/**
 * Chính sách khóa tài khoản (US-01/BD-3). Giá trị bơm từ platform_config,
 * nhưng luật "sai N lần → khóa T phút" thuộc DOMAIN → nhận policy này làm tham số.
 */
public record LockoutPolicy(int maxFailedAttempts, Duration lockoutDuration) {

    public LockoutPolicy {
        if (maxFailedAttempts <= 0) {
            throw new IllegalArgumentException("maxFailedAttempts must be > 0");
        }
        Objects.requireNonNull(lockoutDuration, "lockoutDuration");
        if (lockoutDuration.isNegative() || lockoutDuration.isZero()) {
            throw new IllegalArgumentException("lockoutDuration must be positive");
        }
    }
}