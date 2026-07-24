package com.workflowplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceCredentialRepository extends JpaRepository<ServiceCredentialEntity, UUID> {

        Optional<ServiceCredentialEntity> findByClientIdAndStatus(String clientId, String status);

        long countByServiceIdAndStatus(UUID serviceId, String status);

        @Query("SELECT c FROM ServiceCredentialEntity c WHERE c.status = 'active' AND c.expiresAt IS NOT NULL AND c.expiresAt <= :now")
        List<ServiceCredentialEntity> findAllActiveExpired(@Param("now") Instant now);

        @Modifying
        @Query("UPDATE ServiceCredentialEntity c SET c.status = 'revoked', c.revokedAt = :revokedAt, c.revokedBy = :revokedBy "
                        +
                        "WHERE c.serviceId = :serviceId AND c.status = 'active'")
        int revokeAllActiveByServiceId(@Param("serviceId") UUID serviceId, @Param("revokedBy") UUID revokedBy,
                        @Param("revokedAt") Instant revokedAt);
}