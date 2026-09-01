package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface RevokedTokenRepositoryPort {
    boolean isRevoked(String tokenHash);
    void revoke(String tokenHash, String jti, UUID userId, Instant expiresAt, Instant revokedAt);
    int deleteExpired(Instant now);
}
