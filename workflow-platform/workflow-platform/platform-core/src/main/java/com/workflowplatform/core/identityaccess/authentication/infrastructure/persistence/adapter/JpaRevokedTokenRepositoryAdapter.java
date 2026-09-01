package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.RevokedTokenJpaEntity;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.RevokedTokenSpringDataRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapter triển khai RevokedTokenRepositoryPort quản lý việc ghi và kiểm tra blacklist token trong CSDL.
 */
public final class JpaRevokedTokenRepositoryAdapter implements RevokedTokenRepositoryPort {

    private final RevokedTokenSpringDataRepository repository;

    public JpaRevokedTokenRepositoryAdapter(RevokedTokenSpringDataRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public boolean isRevoked(String tokenHash) {
        if (tokenHash == null || tokenHash.isBlank()) {
            return false;
        }
        return repository.existsByTokenHash(tokenHash.trim());
    }

    @Override
    public void revoke(
            String tokenHash,
            String jti,
            UUID userId,
            Instant expiresAt,
            Instant revokedAt) {
        if (tokenHash == null || tokenHash.isBlank()) {
            return;
        }

        RevokedTokenJpaEntity entity = new RevokedTokenJpaEntity();
        entity.setId(UUID.randomUUID());
        entity.setTokenHash(tokenHash.trim());
        entity.setJti(jti);
        entity.setUserId(userId);
        entity.setExpiryAt(expiresAt == null ? revokedAt.plusSeconds(28800) : expiresAt);
        entity.setRevokedAt(revokedAt);

        repository.save(entity);
    }

    @Override
    public int deleteExpired(Instant now) {
        if (now == null) {
            return 0;
        }
        return repository.deleteByExpiryAtBefore(now);
    }
}