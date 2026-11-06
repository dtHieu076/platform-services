package com.workflowplatform.core.selfhealing.dto.mapper;

import com.workflowplatform.core.selfhealing.domain.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.dto.response.CatalogSuggestionResponse;
import com.workflowplatform.core.selfhealing.dto.response.ErrorCatalogEntryResponse;

public final class ErrorCatalogEntryMapper {

  private ErrorCatalogEntryMapper() {}

  public static ErrorCatalogEntryResponse toResponse(ErrorCatalogEntryEntity e) {
    if (e == null) return null;
    return new ErrorCatalogEntryResponse(
        e.getId(),
        e.getEnvironmentId(),
        e.getCode(),
        e.getScopeProcessDefinitionId(),
        e.getScopeJobType(),
        e.getMatchConditions(),
        e.getBusinessMeaning(),
        e.getOwnerId(),
        e.getSeverity() == null ? null : e.getSeverity().name(),
        e.getSlaHours(),
        e.getHandlingPlan(),
        e.getAutoPolicy(),
        e.getSource(),
        e.getSuggestionStatus() == null ? null : e.getSuggestionStatus().name(),
        e.getApprovedBy(),
        e.getApprovedAt(),
        e.isEnabled(),
        e.getCreatedAt(),
        e.getUpdatedAt());
  }

  public static CatalogSuggestionResponse toSuggestion(ErrorCatalogEntryEntity e) {
    if (e == null) return null;
    return new CatalogSuggestionResponse(
        e.getId(),
        e.getEnvironmentId(),
        e.getCode(),
        e.getScopeJobType(),
        e.getScopeProcessDefinitionId(),
        e.getBusinessMeaning(),
        e.getSeverity() == null ? null : e.getSeverity().name(),
        e.getCreatedAt());
  }
}
