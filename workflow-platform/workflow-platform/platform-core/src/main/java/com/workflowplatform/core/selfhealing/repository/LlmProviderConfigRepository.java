package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.LlmProviderConfigEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LlmProviderConfigRepository extends JpaRepository<LlmProviderConfigEntity, UUID> {

  List<LlmProviderConfigEntity> findByEnvironmentIdAndDeletedAtIsNullOrderByCreatedAtDesc(
      UUID environmentId);

  Optional<LlmProviderConfigEntity> findByIdAndEnvironmentIdAndDeletedAtIsNull(
      UUID id, UUID environmentId);

  Optional<LlmProviderConfigEntity> findFirstByEnvironmentIdAndActiveTrueAndDeletedAtIsNull(
      UUID environmentId);

  @Modifying
  @Query(
      "UPDATE LlmProviderConfigEntity e "
          + "SET e.active = false, e.updatedAt = :now "
          + "WHERE e.environmentId = :envId AND e.active = true")
  int deactivateAllInEnvironment(@Param("envId") UUID envId, @Param("now") Instant now);

  long countByEnvironmentIdAndDeletedAtIsNull(UUID environmentId);
}
