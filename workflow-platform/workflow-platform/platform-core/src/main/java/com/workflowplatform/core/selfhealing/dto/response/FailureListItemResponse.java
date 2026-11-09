package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.UUID;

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