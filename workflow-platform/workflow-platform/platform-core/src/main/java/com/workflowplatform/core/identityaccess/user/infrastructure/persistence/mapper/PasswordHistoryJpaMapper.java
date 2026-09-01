package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.PasswordHistoryJpaEntity;
import java.time.Instant;
import java.util.UUID;

public final class PasswordHistoryJpaMapper {

    public PasswordHistoryJpaEntity toEntity(UUID userId, String passwordHash, Instant createdAt) {
        PasswordHistoryJpaEntity entity = new PasswordHistoryJpaEntity();
        entity.setId(UUID.randomUUID());
        entity.setUserId(userId);
        entity.setPasswordHash(passwordHash);
        entity.setCreatedAt(createdAt);
        return entity;
    }
}
