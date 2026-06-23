package com.reportplatform.core.platformconfig;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface PlatformConfigRepository extends JpaRepository<PlatformConfigEntity, UUID> {

    @Query("SELECT pc FROM PlatformConfigEntity pc WHERE pc.tenant.id = :tenantId AND pc.configKey = :key")
    Optional<PlatformConfigEntity> findByTenantAndKey(@Param("tenantId") UUID tenantId, @Param("key") String key);

    @Query("SELECT pc FROM PlatformConfigEntity pc WHERE pc.tenant IS NULL AND pc.configKey = :key")
    Optional<PlatformConfigEntity> findGlobalByKey(@Param("key") String key);
}
