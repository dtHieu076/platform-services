package com.reportplatform.core.platformconfig;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlatformConfigRepository extends JpaRepository<PlatformConfigEntity, UUID> {

    @Query("SELECT pc FROM PlatformConfigEntity pc WHERE pc.tenant.id = :tenantId AND pc.configKey = :key")
    Optional<PlatformConfigEntity> findByTenantAndKey(@Param("tenantId") UUID tenantId, @Param("key") String key);

    @Query("SELECT pc FROM PlatformConfigEntity pc WHERE pc.isGlobal = true AND pc.configKey = :key")
    Optional<PlatformConfigEntity> findGlobalByKey(@Param("key") String key);
}
