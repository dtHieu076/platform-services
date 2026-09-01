package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceCredentialJpaEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServiceCredentialSpringDataRepository
        extends JpaRepository<ServiceCredentialJpaEntity, UUID> {

    List<ServiceCredentialJpaEntity>
            findByServiceIdOrderByIssuedAtDesc(UUID serviceId);

    Optional<ServiceCredentialJpaEntity>
            findByApiKeyPrefix(String apiKeyPrefix);

    @Modifying
    @Query("""
            update ServiceCredentialJpaEntity credential
               set credential.status = 'revoked',
                   credential.revokedAt = :revokedAt,
                   credential.revokedBy = :revokedBy
             where credential.serviceId = :serviceId
               and credential.status = 'active'
               and credential.revokedAt is null
            """)
    void revokeActive(
            @Param("serviceId") UUID serviceId,
            @Param("revokedAt") Instant revokedAt,
            @Param("revokedBy") UUID revokedBy
    );
}