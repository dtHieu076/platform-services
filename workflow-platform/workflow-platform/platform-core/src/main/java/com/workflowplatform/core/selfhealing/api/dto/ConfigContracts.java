package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ConfigContracts {

  private ConfigContracts() {}

  // ============================================================
  // REQUESTS
  // ============================================================

  public record UpdatePolicyConfigRequest(
      Double autoApproveMinConfidence,
      Integer autoApproveMaxBlastRadius,
      Integer maxAttemptsPerFailure,
      Integer verificationWindowSeconds,
      List<String> allowedActions) {}

  public record UpdateRedactionConfigRequest(Boolean enabled, List<RedactionRuleDto> rules) {

    public record RedactionRuleDto(String id, String variablePattern, String scope) {}
  }

  public record UpdateFeatureFlagRequest(Boolean selfhealingEnabled, Boolean aiEnabled) {}

  public record UpdateSelfHealingConfigRequest(
      Boolean llmEnabled, String llmModel, Boolean suggestionEnabled) {}

  public record CreateLlmProviderConfigRequest(
      String name,
      String provider,
      String baseUrl,
      String model,
      String apiKey,
      Integer timeoutMs,
      Double temperature,
      Integer maxTokens,
      Boolean cacheEnabled,
      Boolean enabled) {}

  public record UpdateLlmProviderConfigRequest(
      String name,
      String provider,
      String baseUrl,
      String model,
      String apiKey,
      Integer timeoutMs,
      Double temperature,
      Integer maxTokens,
      Boolean cacheEnabled,
      Boolean enabled) {}

  public record TestLlmConnectionRequest(
      String provider,
      String baseUrl,
      String model,
      String apiKey,
      Integer timeoutMs,
      Double temperature) {}

  public record PerformanceAlertConfigDto(
      boolean enabled, List<String> channels, List<UUID> webhookIds, String minSeverity) {

    public PerformanceAlertConfigDto {
      channels = channels == null ? List.of() : List.copyOf(channels);
      webhookIds = webhookIds == null ? List.of() : List.copyOf(webhookIds);
      minSeverity = minSeverity == null ? "NEW" : minSeverity;
    }
  }

  // ============================================================
  // RESPONSES
  // ============================================================

  public record PolicyConfigResponse(
      double autoApproveMinConfidence,
      int autoApproveMaxBlastRadius,
      int maxAttemptsPerFailure,
      int verificationWindowSeconds,
      List<String> allowedActions) {

    public PolicyConfigResponse {
      allowedActions = allowedActions == null ? List.of() : List.copyOf(allowedActions);
    }
  }

  public record RedactionConfigResponse(boolean enabled, List<RedactionRuleDto> rules) {

    public RedactionConfigResponse {
      rules = rules == null ? List.of() : List.copyOf(rules);
    }

    public record RedactionRuleDto(String id, String variablePattern, String scope) {}
  }

  public record FeatureFlagResponse(boolean selfhealingEnabled, boolean aiEnabled) {}

  public record LlmProviderConfigResponse(
      UUID id,
      String name,
      String provider,
      String baseUrl,
      String model,
      String apiKeyPrefix,
      int timeoutMs,
      double temperature,
      Integer maxTokens,
      boolean cacheEnabled,
      boolean enabled,
      boolean active,
      Instant createdAt,
      Instant updatedAt) {}

  public record LlmTestConnectionResponse(boolean success, long latencyMs, String errorMessage) {}

  public record SelfHealingConfigResponse(
      boolean llmEnabled,
      String llmProvider,
      String llmModel,
      int maxCallsPerHour,
      boolean suggestionEnabled,
      boolean autoRemediationEnabled) {}

  public record SelfHealingConfigDetailResponse(
      LlmProviderConfigResponse activeLlm,
      List<LlmProviderConfigResponse> llmProviders,
      PolicyConfigResponse policy,
      RedactionConfigResponse redaction,
      FeatureFlagResponse featureFlag) {

    public SelfHealingConfigDetailResponse {
      llmProviders = llmProviders == null ? List.of() : List.copyOf(llmProviders);
    }
  }

  public record AutonomyLevelInfo(
      int level, String label, String description, long sessionsAtLevel, double successRate) {}

  public record AutonomyProgressionResponse(
      AutonomyLevelInfo current,
      AutonomyLevelInfo next,
      boolean canUpgrade,
      String upgradeCriteria,
      long sessionsAtCurrentLevel,
      double currentSuccessRate) {}

  public record AuditExportRow(
      UUID sessionId,
      UUID failureId,
      String actionType,
      String policyDecision,
      UUID approvedBy,
      Instant approvedAt,
      String resultStatus,
      String outcome,
      Instant occurredAt) {}

  public record UpdateAutonomyLevelRequest(int level) {}
}
