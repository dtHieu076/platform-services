package com.workflowplatform.core.selfhealing.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.workflowplatform.core.selfhealing.domain.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.enums.CatalogSuggestionStatus;

public interface ErrorCatalogEntryRepository
    extends JpaRepository<ErrorCatalogEntryEntity, UUID>,
        JpaSpecificationExecutor<ErrorCatalogEntryEntity> {

  List<ErrorCatalogEntryEntity> findByEnvironmentIdAndEnabledTrueOrderBySeverityDesc(
      UUID environmentId);

  List<ErrorCatalogEntryEntity> findBySourceAndSuggestionStatusOrderByCreatedAtDesc(
      String source, CatalogSuggestionStatus suggestionStatus);
}
