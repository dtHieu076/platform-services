package com.yourplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/** Repository for service_credentials (UC-34). */
public interface ServiceCredentialRepository extends JpaRepository<ServiceCredentialEntity, UUID> {

    Optional<ServiceCredentialEntity> findByClientIdAndStatus(String clientId, String status);

    @Modifying
    @Query("UPDATE ServiceCredentialEntity c SET c.status = 'revoked', c.revokedAt = :revokedAt, c.revokedBy = :revokedBy " +
            "WHERE c.serviceId = :serviceId AND c.status = 'active'")
    int revokeAllActiveByServiceId(@Param("serviceId") UUID serviceId, @Param("revokedBy") UUID revokedBy,
                                    @Param("revokedAt") OffsetDateTime revokedAt);
}
