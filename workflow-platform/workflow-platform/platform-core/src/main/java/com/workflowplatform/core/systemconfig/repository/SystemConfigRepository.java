package com.workflowplatform.core.systemconfig.repository;

import com.workflowplatform.core.systemconfig.entity.SystemConfigEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SystemConfigRepository extends JpaRepository<SystemConfigEntity, UUID> {

  @Query(
      """
      SELECT c FROM SystemConfigEntity c
      WHERE (:environmentId IS NULL AND c.environmentId IS NULL
             OR c.environmentId = :environmentId)
        AND c.configGroup = :group
        AND c.configKey = :key
      """)
  Optional<SystemConfigEntity> findByEnvironmentAndGroupAndKey(
      @Param("environmentId") UUID environmentId,
      @Param("group") String group,
      @Param("key") String key);

  List<SystemConfigEntity> findByEnvironmentId(UUID environmentId);

  Optional<SystemConfigEntity> findByEnvironmentIdIsNullAndConfigKey(String configKey);
}
