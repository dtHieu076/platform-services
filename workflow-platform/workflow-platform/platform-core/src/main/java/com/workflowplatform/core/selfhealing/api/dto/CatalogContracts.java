package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class CatalogContracts {

  private CatalogContracts() {}

  // ============================================================
  // REQUESTS
  // ============================================================

  public record CreateErrorCatalogEntryRequest(
      String code,
      UUID scopeProcessDefinitionId,
      String scopeJobType,
      Map<String, Object> matchConditions,
      String businessMeaning,
      UUID ownerId,
      String severity,
      Integer slaHours,
      String handlingPlan,
      Map<String, Object> autoPolicy) {

    public CreateErrorCatalogEntryRequest {
      matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
      autoPolicy = autoPolicy == null ? Map.of() : Map.copyOf(autoPolicy);
    }
  }

  public record UpdateErrorCatalogEntryRequest(
      String code,
      UUID scopeProcessDefinitionId,
      String scopeJobType,
      Map<String, Object> matchConditions,
      String businessMeaning,
      UUID ownerId,
      String severity,
      Integer slaHours,
      String handlingPlan,
      Map<String, Object> autoPolicy,
      Boolean enabled) {

    public UpdateErrorCatalogEntryRequest {
      matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
      autoPolicy = autoPolicy == null ? Map.of() : Map.copyOf(autoPolicy);
    }
  }

  public record ListCatalogRequest(
      Integer page,
      Integer pageSize,
      String source,
      String suggestionStatus,
      Boolean enabled,
      UUID processDefinitionId,
      String jobType,
      String search) {

    public int safePage() {
      return page == null || page < 1 ? 1 : page;
    }

    public int safePageSize() {
      return pageSize == null || pageSize <= 0 ? 20 : Math.min(pageSize, 100);
    }
  }

  public record ApproveCatalogSuggestionRequest(String note) {}

  // ============================================================
  // RESPONSES
  // ============================================================

  public record ErrorCatalogEntryResponse(
      UUID id,
      UUID environmentId,
      String code,
      UUID scopeProcessDefinitionId,
      String scopeJobType,
      Map<String, Object> matchConditions,
      String businessMeaning,
      UUID ownerId,
      String severity,
      Integer slaHours,
      String handlingPlan,
      Map<String, Object> autoPolicy,
      String source,
      String suggestionStatus,
      UUID approvedBy,
      Instant approvedAt,
      boolean enabled,
      Instant createdAt,
      Instant updatedAt) {

    public ErrorCatalogEntryResponse {
      matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
      autoPolicy = autoPolicy == null ? Map.of() : Map.copyOf(autoPolicy);
    }
  }

  public record CatalogSuggestionResponse(
      UUID id,
      UUID environmentId,
      String code,
      String scopeJobType,
      UUID scopeProcessDefinitionId,
      String businessMeaning,
      String severity,
      Map<String, Object> matchConditions,
      String handlingPlan,
      Map<String, Object> playbook,
      Double confidence,
      Long estimatedMttrSeconds,
      UUID sourceSessionId,
      String rootCauseSummary,
      int stepCount,
      Instant createdAt) {

    public CatalogSuggestionResponse {
      matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
      playbook = playbook == null ? Map.of() : Map.copyOf(playbook);
    }
  }
}
