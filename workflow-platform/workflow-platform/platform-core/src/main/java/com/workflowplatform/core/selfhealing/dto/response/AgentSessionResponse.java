package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AgentSessionResponse(
        UUID id, UUID failureId, String status, String mode, String outcome,
        int stepCount, int writeCount, long tokensPrompt, long tokensCompletion,
        Map<String, Object> briefing, Map<String, Object> report,
        List<StepView> steps,
        Instant createdAt, Instant endedAt) {

    public AgentSessionResponse {
        steps = steps == null ? List.of() : List.copyOf(steps);
    }

    public record StepView(
            int seq, String type, String role, String content,
            String toolName, Map<String, Object> toolArgs, Map<String, Object> toolResult,
            String evidenceRef, String policyDecision,
            String riskTier,
            Instant createdAt) {
    }
}
