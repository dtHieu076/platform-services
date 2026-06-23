package com.reportplatform.core.consumer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConsumerRepository extends JpaRepository<ConsumerRegistrationEntity, UUID> {

    @Query("SELECT c FROM ConsumerRegistrationEntity c WHERE c.apiKeyHash = :hash AND c.status = 'ACTIVE'")
    Optional<ConsumerRegistrationEntity> findByApiKeyHashAndActive(@Param("hash") String apiKeyHash);

    @Query("SELECT c FROM ConsumerRegistrationEntity c WHERE c.tenant.id = :tenantId AND c.status = 'ACTIVE'")
    Optional<ConsumerRegistrationEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);
}
