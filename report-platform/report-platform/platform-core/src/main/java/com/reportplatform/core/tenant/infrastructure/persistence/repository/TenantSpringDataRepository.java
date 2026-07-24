package com.reportplatform.core.tenant.infrastructure.persistence.repository;

import com.reportplatform.core.tenant.infrastructure.persistence.entity.TenantJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Framework repo — chỉ dùng NỘI BỘ tầng infrastructure.
 * KHÔNG expose ra application (application chỉ biết TenantRepository port).
 */
public interface TenantSpringDataRepository extends JpaRepository<TenantJpaEntity, UUID> {

    Optional<TenantJpaEntity> findByTenantCode(String tenantCode);

    boolean existsByTenantCode(String tenantCode);
}
