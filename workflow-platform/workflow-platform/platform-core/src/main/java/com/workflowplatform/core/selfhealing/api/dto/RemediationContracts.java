package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class RemediationContracts {

    private RemediationContracts() {
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    public record ApproveRemediationRequest(String note) {
    }

    public record RejectRemediationRequest(String reason) {
    }

    public record ExecuteRemediationRequest(String actionType, Map<String, Object> params) {

        public ExecuteRemediationRequest {
            params = params == null ? Map.of() : Map.copyOf(params);
        }
    }

    // ============================================================
    // RESPONSES
    // ============================================================

    public record RemediationRunResponse(
            UUID id,
            UUID failureId,
            String actionType,
            Map<String, Object> params,
            String status,
            String policyDecision,
            String policyReason,
            UUID approvedBy,
            Instant approvedAt,
            Instant executedAt,
            Map<String, Object> executionResult,
            Map<String, Object> verificationResult,
            Instant verifiedAt,
            int attemptCount,
            Instant createdAt,
            Instant updatedAt) {

        public RemediationRunResponse {
            params = params == null ? Map.of() : Map.copyOf(params);
            executionResult = executionResult == null ? Map.of() : Map.copyOf(executionResult);
            verificationResult = verificationResult == null ? Map.of() : Map.copyOf(verificationResult);
        }
    }

    public record DryRunResponse(
            String actionType,
            Map<String, Object> params,
            String decision,
            String reason,
            boolean autoExecutable) {

        public DryRunResponse {
            params = params == null ? Map.of() : Map.copyOf(params);
        }
    }
}