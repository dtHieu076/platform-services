package com.workflowplatform.core.identityaccess.authentication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "revoked_tokens")
@Getter
@Setter
@NoArgsConstructor
public class RevokedTokenEntity {

    @Id
    private UUID id;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(name = "jti")
    private String jti;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "revoked_at", nullable = false)
    private Instant revokedAt;

    @Column(name = "expiry_at", nullable = false)
    private Instant expiryAt;

    public static RevokedTokenEntity create(
            String tokenHash, String jti, UUID userId, Instant expiryAt, Instant now) {
        Objects.requireNonNull(tokenHash, "tokenHash");
        Objects.requireNonNull(expiryAt, "expiryAt");
        Objects.requireNonNull(now, "now");

        RevokedTokenEntity entity = new RevokedTokenEntity();
        entity.setId(UUID.randomUUID());
        entity.setTokenHash(tokenHash);
        entity.setJti(jti);
        entity.setUserId(userId);
        entity.setRevokedAt(now);
        entity.setExpiryAt(expiryAt);
        return entity;
    }
}