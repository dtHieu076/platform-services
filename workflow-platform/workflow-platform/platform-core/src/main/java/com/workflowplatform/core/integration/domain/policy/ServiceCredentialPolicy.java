package com.workflowplatform.core.integration.domain.policy;

import java.time.Instant;

public final class ServiceCredentialPolicy {
    public void validateExpiry(Instant expiresAt, Instant now) {
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new IllegalArgumentException("credential expiry must be in the future");
        }
    }
}
