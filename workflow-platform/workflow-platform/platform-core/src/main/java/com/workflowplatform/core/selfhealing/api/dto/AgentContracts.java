package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AgentContracts {

  private AgentContracts() {}

  // ============================================================
  // REQUESTS
  // ============================================================

  public record AnswerAgentQuestionRequest(String answer) {}

  // ============================================================
  // RESPONSES
  // ============================================================

  public record AgentSessionResponse(
      UUID id,
      UUID failureId,
      String status,
      String mode,
      String outcome,
      int stepCount,
      int writeCount,
      long tokensPrompt,
      long tokensCompletion,
      Integer estimatedManualMinutes,
      int humanTouchesCount,
      int autoActionsCount,
      String reportMarkdown,
      Map<String, Object> briefing,
      Map<String, Object> report,
      PlanView plan,
      List<StepView> steps,
      Instant createdAt,
      Instant endedAt) {

    public AgentSessionResponse {
      steps = steps == null ? List.of() : List.copyOf(steps);
    }

    public record PlanView(
        UUID id,
        int version,
        String status,
        String rationale,
        List<PlanStepView> steps,
        Instant createdAt,
        Instant updatedAt,
        Instant completedAt) {

      public PlanView {
        steps = steps == null ? List.of() : List.copyOf(steps);
      }
    }

    public record PlanStepView(
        int index,
        String description,
        String expectedTool,
        Map<String, Object> expectedParams,
        String status,
        String outcome,
        List<String> evidenceRefs,
        Instant startedAt,
        Instant completedAt) {

      public PlanStepView {
        expectedParams = expectedParams == null ? Map.of() : Map.copyOf(expectedParams);
        evidenceRefs = evidenceRefs == null ? List.of() : List.copyOf(evidenceRefs);
      }
    }

    public record StepView(
        int seq,
        String type,
        String role,
        String content,
        String toolName,
        Map<String, Object> toolArgs,
        Map<String, Object> toolResult,
        String evidenceRef,
        String policyDecision,
        String riskTier,
        Instant createdAt) {}
  }

  public record AgentReportResponse(UUID sessionId, String markdown, Instant generatedAt) {}

  public record RoiTrendPoint(String periodStart, long savedMinutes, int sessionCount) {}

  public record AgentRoiOverviewResponse(
      String from,
      String to,
      long totalSessions,
      long completedSuccess,
      long completedPartial,
      long failed,
      long totalEstimatedMinutesSaved,
      double avgHumanTouchesPerIncident,
      List<RoiTrendPoint> trend) {

    public AgentRoiOverviewResponse {
      trend = trend == null ? List.of() : List.copyOf(trend);
    }
  }
}
