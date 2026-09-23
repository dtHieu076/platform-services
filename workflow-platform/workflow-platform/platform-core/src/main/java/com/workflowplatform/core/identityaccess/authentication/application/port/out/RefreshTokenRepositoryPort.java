package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import com.workflowplatform.core.identityaccess.authentication.domain.model.RefreshTokenSession;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepositoryPort {
    RefreshTokenSession save(RefreshTokenSession session);
    Optional<RefreshTokenSession> findByHashForUpdate(String tokenHash);
    void revokeFamily(UUID familyId, Instant revokedAt, String reason);
    void revokeAllByUserId(UUID userId, Instant revokedAt, String reason);
    int deleteExpired(Instant now);
}
