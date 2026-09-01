package com.workflowplatform.core.identityaccess.authentication.infrastructure.time;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Instant;
import java.util.Objects;

/**
 * Adapter cung cấp thời gian nghiệp vụ cho Module Authentication.
 * Ủy quyền trực tiếp qua ClockPort dùng chung ở tầng Shared.
 */
public final class AuthenticationClockAdapter implements AuthenticationClockPort {

    private final ClockPort clockPort;

    public AuthenticationClockAdapter(ClockPort clockPort) {
        this.clockPort = Objects.requireNonNull(clockPort, "clockPort");
    }

    @Override
    public Instant now() {
        return clockPort.now();
    }
}