package com.workflowplatform.core.shared.application.port.out;

import java.time.Instant;

/**
 * Technology-neutral source of the current business timestamp.
 *
 * <p>The contract intentionally exposes only {@link Instant}. Durations such as
 * TTL, timeout, retry backoff and scheduling intervals belong to the capability
 * that owns those policies, not to the clock.</p>
 */
@FunctionalInterface
public interface ClockPort {
    Instant now();
}
