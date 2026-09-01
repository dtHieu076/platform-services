package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface PasswordResetTokenPort {
    void store(UUID userId, String tokenHash, Instant expiresAt);
}
