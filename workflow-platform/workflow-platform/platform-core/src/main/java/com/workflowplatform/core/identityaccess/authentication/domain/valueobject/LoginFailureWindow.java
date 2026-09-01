package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

import java.time.Instant;

public record LoginFailureWindow(int failedAttempts, Instant firstFailureAt, Instant lockedUntil) {
    public boolean isLockedAt(Instant now) { return lockedUntil != null && lockedUntil.isAfter(now); }
}
