package com.workflowplatform.core.identityaccess.authentication.domain.model;

import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.TokenHash;
import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.TokenJti;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain Model đại diện cho một Token JWT đã bị thu hồi trong hệ thống.
 */
public record RevokedToken(
        UUID id,
        TokenHash tokenHash,
        TokenJti jti,
        UUID userId,
        Instant revokedAt,
        Instant expiryAt) {

    public RevokedToken {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(tokenHash, "tokenHash");
        Objects.requireNonNull(revokedAt, "revokedAt");
        Objects.requireNonNull(expiryAt, "expiryAt");
    }

    public static RevokedToken createNew(
            String tokenHash,
            String jti,
            UUID userId,
            Instant expiryAt,
            Instant now) {
        return new RevokedToken(
                UUID.randomUUID(),
                TokenHash.of(tokenHash),
                jti == null || jti.isBlank() ? null : TokenJti.of(jti),
                userId,
                now,
                expiryAt);
    }

    public boolean isExpiredAt(Instant now) {
        return expiryAt.isBefore(now) || expiryAt.equals(now);
    }
}