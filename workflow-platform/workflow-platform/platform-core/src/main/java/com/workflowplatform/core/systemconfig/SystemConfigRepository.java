package com.workflowplatform.core.systemconfig;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for system_configs (UC-41 -> UC-46). environment_id is nullable
 * for global configuration (e.g. SSO), so lookups use an explicit null-safe
 * JPQL predicate rather than a derived query method.
 */
public interface SystemConfigRepository extends JpaRepository<SystemConfigEntity, UUID> {

    @Query("SELECT c FROM SystemConfigEntity c WHERE " +
            "(:environmentId IS NULL AND c.environmentId IS NULL OR c.environmentId = :environmentId) " +
            "AND c.configGroup = :configGroup AND c.configKey = :configKey")
    Optional<SystemConfigEntity> findByEnvironmentIdAndConfigGroupAndConfigKey(
            @Param("environmentId") UUID environmentId, @Param("configGroup") String configGroup, @Param("configKey") String configKey);

    List<SystemConfigEntity> findByEnvironmentId(UUID environmentId);

    Optional<SystemConfigEntity> findByConfigKey(String configKey);
}
