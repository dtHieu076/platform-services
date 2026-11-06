package com.workflowplatform.core.selfhealing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.selfhealing")
public record SelfHealingProperties(
        Detection detection,
        Triage triage,
        Stuck stuck,
        Silent silent,
        Llm llm,
        Suggestion suggestion,
        Analytics analytics,
        Remediation remediation,
        Approval approval,
        Agent agent) {

    public record Detection(Integer pollIntervalMs, Integer lookbackMinutes) {
    }

    public record Triage(Integer pollIntervalMs, Integer batchSize) {
    }

    public record Stuck(Boolean enabled, Double baselineFactor, Integer minBuckets) {
    }

    public record Silent(Long heartbeatTimeoutMs) {
    }

    public record Llm(
            Boolean enabled, String provider, String baseUrl, String apiKey, String model,
            Integer timeoutSeconds, Double temperature,
            Integer maxCallsPerHour, Integer cacheTtlMinutes) {
    }

    public record Suggestion(Boolean enabled, Long pollIntervalMs, Integer lookbackHours) {
    }

    public record Analytics(Integer mttrWindowDays) {
    }

    public record Remediation(
            Long pollIntervalMs, Integer maxAttemptsPerFailure,
            Integer verificationWindowSeconds,
            Double autoApproveMinConfidence, Integer autoApproveMaxBlastRadius) {
    }

    public record Approval(Integer tokenTtlMinutes, String publicBaseUrl, String hmacSecret) {
    }

    public record Agent(
            Boolean enabled,
            Integer pollIntervalMs,
            Integer runnerPoolSize,
            Integer readPoolSize,
            Integer leaseSeconds,
            Integer maxSteps,
            Integer maxWrites,
            Long maxTokens,
            Integer maxSessionMinutes,
            Integer maxTransientFailures,
            Integer contextWindowCompressPct,
            Integer waitAndCheckMaxSeconds) {
    }
}