package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.time.Instant;

public interface AuthenticationClockPort {
    Instant now();
}
