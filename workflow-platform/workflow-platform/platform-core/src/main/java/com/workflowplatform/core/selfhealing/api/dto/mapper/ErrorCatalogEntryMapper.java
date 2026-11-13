package com.workflowplatform.core.selfhealing.api.dto.mapper;

import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.CatalogSuggestionResponse;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ErrorCatalogEntryResponse;
import com.workflowplatform.core.selfhealing.domain.catalog.entity.ErrorCatalogEntryEntity;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    Map<String, Object> playbook = e.getPlaybookJson() == null ? Map.of() : e.getPlaybookJson();

    Double confidence = extractDouble(playbook, "confidence");
    Long mttr = extractLong(playbook, "sourceSession", "mttrSeconds");
    UUID sourceSessionId = extractUuid(playbook, "sourceSession", "sessionId");
    String rootCauseSummary = extractString(playbook, "rootCause", "summary");

    int stepCount = 0;
    if (playbook.get("steps") instanceof List<?> l) stepCount = l.size();

    return new CatalogSuggestionResponse(
        e.getId(),
        e.getEnvironmentId(),
        e.getCode(),
        e.getScopeJobType(),
        e.getScopeProcessDefinitionId(),
        e.getBusinessMeaning(),
        e.getSeverity() == null ? null : e.getSeverity().name(),
        e.getMatchConditions(),
        e.getHandlingPlan(),
        playbook,
        confidence,
        mttr,
        sourceSessionId,
        rootCauseSummary,
        stepCount,
        e.getCreatedAt());
  }

  // ── extract nested fields từ playbook JSONB với null-safety ──

  private static Double extractDouble(Map<String, Object> m, String key) {
    Object v = m.get(key);
    return v instanceof Number n ? n.doubleValue() : null;
  }

  private static Long extractLong(Map<String, Object> m, String nestedKey, String key) {
    Object inner = m.get(nestedKey);
    if (!(inner instanceof Map<?, ?> nm)) return null;
    Object v = nm.get(key);
    return v instanceof Number n ? n.longValue() : null;
  }

  private static UUID extractUuid(Map<String, Object> m, String nestedKey, String key) {
    Object inner = m.get(nestedKey);
    if (!(inner instanceof Map<?, ?> nm)) return null;
    Object v = nm.get(key);
    if (v == null) return null;
    try {
      return UUID.fromString(String.valueOf(v));
    } catch (IllegalArgumentException ex) {
      return null;
    }
  }

  private static String extractString(Map<String, Object> m, String nestedKey, String key) {
    Object inner = m.get(nestedKey);
    if (!(inner instanceof Map<?, ?> nm)) return null;
    Object v = nm.get(key);
    return v == null ? null : String.valueOf(v);
  }
}
