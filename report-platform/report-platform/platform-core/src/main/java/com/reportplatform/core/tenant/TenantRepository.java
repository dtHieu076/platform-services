package com.reportplatform.core.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<TenantEntity, UUID> {

    boolean existsByTenantCode(String tenantCode);

    Optional<TenantEntity> findByTenantCode(String tenantCode);

    @Query("SELECT t FROM TenantEntity t WHERE t.id = :id AND t.status = 'ACTIVE'")
    Optional<TenantEntity> findActiveById(@Param("id") UUID id);
}
