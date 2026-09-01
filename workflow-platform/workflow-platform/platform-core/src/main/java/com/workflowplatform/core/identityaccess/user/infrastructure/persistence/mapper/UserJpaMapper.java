package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserJpaEntity;

public final class UserJpaMapper {

    public UserAccount toDomain(UserJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        return UserAccount.reconstitute(
                entity.getId(),
                entity.getEmail(),
                entity.getDisplayName(),
                entity.getPasswordHash(),
                entity.getStatus(),
                entity.isMustChangePassword(),
                entity.getLastLoginAt(),
                entity.getDeletedAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public UserJpaEntity toEntity(UserAccount domain) {
        if (domain == null) {
            return null;
        }

        UserJpaEntity entity = new UserJpaEntity();
        entity.setId(domain.id().value());
        entity.setEmail(domain.email().value());
        entity.setDisplayName(domain.displayName().value());
        entity.setPasswordHash(domain.passwordHash().value());
        entity.setStatus(domain.status().dbValue());
        entity.setMustChangePassword(domain.mustChangePassword());
        entity.setLastLoginAt(domain.lastLoginAt());
        entity.setDeletedAt(domain.deletedAt());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}