package com.reportplatform.core.provider;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProviderRepository extends JpaRepository<ProviderRegistrationEntity, UUID> {

    @Query("SELECT p FROM ProviderRegistrationEntity p WHERE p.apiKeyHash = :hash AND p.status = 'ACTIVE'")
    Optional<ProviderRegistrationEntity> findByApiKeyHashAndActive(@Param("hash") String apiKeyHash);

    @Query("SELECT p FROM ProviderRegistrationEntity p WHERE p.tenant.id = :tenantId AND p.status = 'ACTIVE'")
    Optional<ProviderRegistrationEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    boolean existsByTenantIdAndStatus(UUID tenantId, ProviderRegistrationEntity.ProviderStatus status);
}
