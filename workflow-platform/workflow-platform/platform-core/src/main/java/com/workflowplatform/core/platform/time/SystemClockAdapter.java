package com.workflowplatform.core.platform.time;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.workflowplatform.core.shared.application.port.out.ClockPort;

/** JVM-backed implementation of the common business clock. */
public final class SystemClockAdapter implements ClockPort {
    private final Clock clock;

    public SystemClockAdapter(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Instant now() {
        return clock.instant();
    }
}
