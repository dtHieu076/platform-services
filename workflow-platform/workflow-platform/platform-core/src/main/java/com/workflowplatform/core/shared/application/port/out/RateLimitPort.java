package com.workflowplatform.core.shared.application.port.out;

import java.time.Duration;
import java.util.Objects;

import com.workflowplatform.core.shared.application.result.RateLimitDecision;

/** Technology-neutral fixed-window rate-limit boundary. */
public interface RateLimitPort {

    RateLimitDecision evaluate(String key, long limit, Duration window);

    static String requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("RATE_LIMIT_KEY_REQUIRED");
        }
        return key.trim();
    }

    static long requireLimit(long limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("RATE_LIMIT_MUST_BE_POSITIVE");
        }
        return limit;
    }

    static Duration requireWindow(Duration window) {
        Objects.requireNonNull(window, "window");
        if (window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("RATE_LIMIT_WINDOW_MUST_BE_POSITIVE");
        }
        return window;
    }
}
