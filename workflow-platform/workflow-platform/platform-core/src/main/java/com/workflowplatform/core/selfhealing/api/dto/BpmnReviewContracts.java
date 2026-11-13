package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BpmnReviewContracts {
  private BpmnReviewContracts() {}

  public record ReviewFindingRequest(String note) {}

  public record BpmnReviewResponse(
      UUID id,
      UUID environmentId,
      UUID processDefinitionId,
      UUID processDefinitionVersionId,
      String bpmnProcessKey,
      Map<String, Object> errorContext,
      int versionNumber,
      String status,
      String trigger,
      String summary,
      String errorMessage,
      long tokensPrompt,
      long tokensCompletion,
      int totalFindings,
      int openFindings,
      int acceptedFindings,
      int dismissedFindings,
      List<BpmnFindingResponse> findings,
      Instant createdAt,
      Instant startedAt,
      Instant completedAt,
      Instant updatedAt) {

    public BpmnReviewResponse {
      errorContext = errorContext == null ? Map.of() : Map.copyOf(errorContext);
      findings = findings == null ? List.of() : List.copyOf(findings);
    }
  }

  public record BpmnFindingResponse(
      UUID id,
      UUID reviewId,
      String ruleId,
      String severity,
      String elementId,
      String elementName,
      String title,
      String impact,
      String suggestedPatch,
      Double confidence,
      int priority,
      String reviewStatus,
      UUID reviewedBy,
      Instant reviewedAt,
      String reviewNote,
      Instant createdAt) {}
}
