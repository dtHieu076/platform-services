package com.workflowplatform.core.identityaccess.authentication.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RefreshTokenSession(
        UUID id, UUID userId, String tokenHash, UUID familyId,
        UUID parentTokenId, UUID replacedByTokenId, Instant issuedAt,
        Instant expiresAt, Instant absoluteExpiresAt, Instant rotatedAt,
        Instant revokedAt, String revocationReason, String createdIp,
        String userAgent) {
    public RefreshTokenSession {
        Objects.requireNonNull(id); Objects.requireNonNull(userId);
        Objects.requireNonNull(tokenHash); Objects.requireNonNull(familyId);
        Objects.requireNonNull(issuedAt); Objects.requireNonNull(expiresAt);
        Objects.requireNonNull(absoluteExpiresAt);
    }
    public boolean activeAt(Instant now) {
        return revokedAt == null && rotatedAt == null && now.isBefore(expiresAt) && now.isBefore(absoluteExpiresAt);
    }
    public boolean rotated() { return rotatedAt != null; }
    public RefreshTokenSession rotate(UUID replacementId, Instant now) {
        return new RefreshTokenSession(id,userId,tokenHash,familyId,parentTokenId,replacementId,issuedAt,expiresAt,absoluteExpiresAt,now,revokedAt,revocationReason,createdIp,userAgent);
    }
}
