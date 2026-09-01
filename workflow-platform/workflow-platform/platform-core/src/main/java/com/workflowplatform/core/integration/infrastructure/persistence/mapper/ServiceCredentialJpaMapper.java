package com.workflowplatform.core.integration.infrastructure.persistence.mapper;

import com.workflowplatform.core.integration.domain.model.ServiceCredential;
import com.workflowplatform.core.integration.domain.valueobject.ApiKeyHash;
import com.workflowplatform.core.integration.domain.valueobject.ApiKeyPrefix;
import com.workflowplatform.core.integration.domain.valueobject.CredentialId;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceCredentialJpaEntity;

public final class ServiceCredentialJpaMapper {

    public ServiceCredential toDomain(
            ServiceCredentialJpaEntity entity
    ) {
        return new ServiceCredential(
                CredentialId.of(entity.getId()),
                entity.getServiceId(),
                entity.getCredentialType(),
                entity.getLabel(),
                ApiKeyPrefix.of(entity.getApiKeyPrefix()),
                ApiKeyHash.of(entity.getSecretHash()),
                entity.getStatus(),
                entity.getIssuedAt(),
                entity.getExpiresAt(),
                entity.getRevokedAt(),
                entity.getIssuedBy(),
                entity.getRevokedBy()
        );
    }

    public ServiceCredentialJpaEntity toEntity(
            ServiceCredential credential
    ) {
        var entity = new ServiceCredentialJpaEntity();

        entity.setId(credential.id().value());
        entity.setServiceId(credential.serviceId());
        entity.setCredentialType(
                credential.credentialType()
        );
        entity.setLabel(credential.label());
        entity.setApiKeyPrefix(
                credential.apiKeyPrefix().value()
        );
        entity.setSecretHash(
                credential.apiKeyHash().value()
        );
        entity.setStatus(credential.status());
        entity.setIssuedAt(credential.issuedAt());
        entity.setExpiresAt(credential.expiresAt());
        entity.setRevokedAt(credential.revokedAt());
        entity.setIssuedBy(credential.issuedBy());
        entity.setRevokedBy(credential.revokedBy());

        return entity;
    }
}