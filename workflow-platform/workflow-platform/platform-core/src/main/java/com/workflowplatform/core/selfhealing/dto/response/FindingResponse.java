package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.UUID;

public record FindingResponse(
    UUID id,
    String evidenceId,
    String evidenceGroup,
    String content,
    String dataRef,
    Double confidence,
    Instant createdAt) {}
