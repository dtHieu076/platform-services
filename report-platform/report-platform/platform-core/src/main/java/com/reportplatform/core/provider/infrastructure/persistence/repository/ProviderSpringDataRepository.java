package com.reportplatform.core.provider.infrastructure.persistence.repository;

import com.reportplatform.core.provider.infrastructure.persistence.entity.ProviderJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderSpringDataRepository extends JpaRepository<ProviderJpaEntity, UUID> {
    Optional<ProviderJpaEntity> findByApiKeyPrefix(String prefix);
    boolean existsByTenantIdAndProviderCode(UUID tenantId, String providerCode);

    long countByTenantIdAndStatus(UUID tenantId, String status);

    List<ProviderJpaEntity> findByTenantIdAndStatus(UUID tenantId, String status);
}