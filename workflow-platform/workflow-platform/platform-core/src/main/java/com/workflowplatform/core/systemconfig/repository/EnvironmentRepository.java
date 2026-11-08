package com.workflowplatform.core.systemconfig.repository;

import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnvironmentRepository extends JpaRepository<EnvironmentEntity, UUID> {

  Optional<EnvironmentEntity> findByName(String name);

  boolean existsByName(String name);

  @Query(
      """
      SELECT e FROM EnvironmentEntity e
      WHERE e.organizationId = :organizationId
      ORDER BY e.isDefault DESC, e.createdAt ASC
      """)
  List<EnvironmentEntity> findAllByOrganizationIdOrderByDefaultThenCreated(
      @Param("organizationId") UUID organizationId);
}