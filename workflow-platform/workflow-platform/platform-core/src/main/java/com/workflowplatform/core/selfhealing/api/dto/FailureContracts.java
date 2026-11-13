package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class FailureContracts {

    private FailureContracts() {
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    public record ListFailuresRequest(
            Integer page,
            Integer pageSize,
            List<String> status,
            List<String> severity,
            List<String> type,
            UUID processDefinitionId,
            String elementId,
            String jobType,
            String fingerprint,
            Instant detectedAfter,
            Instant detectedBefore) {

        public ListFailuresRequest {
            status = status == null ? List.of() : List.copyOf(status);
            severity = severity == null ? List.of() : List.copyOf(severity);
            type = type == null ? List.of() : List.copyOf(type);
        }

        public int safePage() {
            return page == null || page < 1 ? 1 : page;
        }

        public int safePageSize() {
            return pageSize == null || pageSize <= 0 ? 20 : Math.min(pageSize, 100);
        }
    }

    public record EscalateFailureRequest(String reason) {
    }

    // ============================================================
    // RESPONSES
    // ============================================================

    public record FailureDetailResponse(
            UUID id,
            UUID environmentId,
            String fingerprint,
            String type,
            String status,
            String severity,
            UUID processDefinitionId,
            String processName,
            Integer processDefinitionVersion,
            String elementId,
            String elementName,
            String jobType,
            String errorCode,
            String normalizedMessage,
            List<UUID> affectedInstanceIds,
            int affectedInstanceCount,
            String classificationSource,
            Map<String, Object> diagnosis,
            Map<String, Object> impact,
            UUID ownerTeamId,
            String ownerTeamName,
            Instant slaDeadline,
            Instant detectedAt,
            Instant triagedAt,
            Instant resolvedAt,
            Instant createdAt,
            Instant updatedAt,
            List<FindingResponse> findings,
            List<FailureTransitionResponse> transitions) {

        public FailureDetailResponse {
            affectedInstanceIds = affectedInstanceIds == null ? List.of() : List.copyOf(affectedInstanceIds);
            findings = findings == null ? List.of() : List.copyOf(findings);
            transitions = transitions == null ? List.of() : List.copyOf(transitions);
            diagnosis = diagnosis == null ? Map.of() : Map.copyOf(diagnosis);
            impact = impact == null ? Map.of() : Map.copyOf(impact);
        }
    }

    public record FailureListItemResponse(
            UUID id,
            String fingerprint,
            String type,
            String status,
            String severity,
            UUID processDefinitionId,
            String processName,
            Integer processDefinitionVersion,
            String elementId,
            String elementName,
            String jobType,
            String errorCode,
            String normalizedMessage,
            int affectedInstanceCount,
            String classificationSource,
            Instant slaDeadline,
            Instant detectedAt,
            Instant triagedAt,
            Instant resolvedAt,
            int agentSessionCount,
            String lastAgentSessionStatus,
            String lastAgentSessionOutcome) {
    }

    public record FailureSummaryResponse(
            long pendingApproval,
            long investigating,
            long resolved24h,
            double mttr24hSeconds) {
    }

    public record FailureTransitionResponse(
            String id,
            String fromStatus,
            String toStatus,
            String reason,
            String actorType,
            String actorId,
            String actorName,
            Instant occurredAt) {
    }

    public record FindingResponse(
            UUID id,
            String evidenceId,
            String evidenceGroup,
            String content,
            String dataRef,
            Double confidence,
            Instant createdAt) {
    }
}