package com.workflowplatform.core.systemconfig.infrastructure.persistence.repository;

import com.workflowplatform.core.systemconfig.infrastructure.persistence.entity.SystemConfigJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SystemConfigSpringDataRepository
    extends JpaRepository<SystemConfigJpaEntity, UUID> {
  @Query(
      "SELECT c FROM SystemConfigJpaEntity c WHERE (:environmentId IS NULL AND c.environmentId IS"
          + " NULL OR c.environmentId = :environmentId) AND c.configGroup = :configGroup AND"
          + " c.configKey = :configKey")
  Optional<SystemConfigJpaEntity> findByEnvironmentIdAndConfigGroupAndConfigKey(
      @Param("environmentId") UUID environmentId,
      @Param("configGroup") String configGroup,
      @Param("configKey") String configKey);

  List<SystemConfigJpaEntity> findByEnvironmentId(UUID environmentId);

  Optional<SystemConfigJpaEntity> findByConfigKey(String configKey);
}
