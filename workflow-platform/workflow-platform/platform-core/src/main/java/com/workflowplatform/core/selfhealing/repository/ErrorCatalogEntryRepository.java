package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.catalog.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.catalog.enums.CatalogSuggestionStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ErrorCatalogEntryRepository
    extends JpaRepository<ErrorCatalogEntryEntity, UUID>,
        JpaSpecificationExecutor<ErrorCatalogEntryEntity> {

  List<ErrorCatalogEntryEntity> findByEnvironmentIdAndEnabledTrueOrderBySeverityDesc(
      UUID environmentId);

  List<ErrorCatalogEntryEntity> findBySourceAndSuggestionStatusOrderByCreatedAtDesc(
      String source, CatalogSuggestionStatus suggestionStatus);

  @Query(
      """
      SELECT COUNT(e) FROM ErrorCatalogEntryEntity e
      WHERE e.environmentId = :envId
        AND e.code = :code
        AND e.suggestionStatus IN (
            com.workflowplatform.core.selfhealing.domain.catalog.enums.CatalogSuggestionStatus.PENDING,
            com.workflowplatform.core.selfhealing.domain.catalog.enums.CatalogSuggestionStatus.APPROVED)
        AND (e.scopeProcessDefinitionId = :pdId
             OR (e.scopeProcessDefinitionId IS NULL AND :pdId IS NULL))
        AND (e.scopeJobType = :jobType
             OR (e.scopeJobType IS NULL AND :jobType IS NULL))
      """)
  long countPendingOrApprovedForScope(
      @Param("envId") UUID envId,
      @Param("pdId") UUID pdId,
      @Param("jobType") String jobType,
      @Param("code") String code);

  default boolean existsPendingOrApprovedForScope(
      UUID envId, UUID pdId, String jobType, String code) {
    return countPendingOrApprovedForScope(envId, pdId, jobType, code) > 0;
  }
}
