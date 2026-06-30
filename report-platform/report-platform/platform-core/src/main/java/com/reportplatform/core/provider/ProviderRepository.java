// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/provider/ProviderRepository.java

package com.reportplatform.core.provider;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface ProviderRepository extends JpaRepository<ProviderRegistrationEntity, UUID> {

    // Thực hiện JOIN FETCH kiểm tra Tenant phải hoạt động (ACTIVE) cùng lúc [1]
    @Query("SELECT p FROM ProviderRegistrationEntity p JOIN FETCH p.tenant t " +
            "WHERE p.apiKeyHash = :hash " +
            "AND p.status = com.reportplatform.core.provider.ProviderRegistrationEntity.ProviderStatus.ACTIVE " +
            "AND t.status = com.reportplatform.core.tenant.TenantEntity.TenantStatus.ACTIVE")
    Optional<ProviderRegistrationEntity> findByApiKeyHashAndActive(@Param("hash") String apiKeyHash);

    @Query("SELECT p FROM ProviderRegistrationEntity p WHERE p.tenant.id = :tenantId AND p.status = 'ACTIVE'")
    Optional<ProviderRegistrationEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    boolean existsByTenantIdAndStatus(UUID tenantId, ProviderRegistrationEntity.ProviderStatus status);
}