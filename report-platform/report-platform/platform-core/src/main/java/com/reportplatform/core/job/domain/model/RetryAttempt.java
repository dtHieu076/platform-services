package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * Entity con ghi lại 1 lần retry của job.
 *
 * @param attemptNumber số thứ tự retry (bắt đầu 1)
 * @param failureReason lý do fail của lần trước dẫn đến retry này
 * @param attemptedAt   thời điểm retry
 */
public record RetryAttempt(
        int attemptNumber,
        String failureReason,
        Instant attemptedAt
) implements ValueObject {

    public RetryAttempt {
        if (attemptNumber < 1) throw new IllegalArgumentException("attemptNumber >= 1");
        Objects.requireNonNull(attemptedAt, "attemptedAt");
    }

    public static RetryAttempt of(int n, String reason) {
        return new RetryAttempt(n, reason, Instant.now());
    }
}
