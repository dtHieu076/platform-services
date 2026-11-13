package com.workflowplatform.core.selfhealing.domain.performance.vo;

import java.time.Instant;
import java.util.UUID;

public record CorrelatedChange(
    UUID changeEventId,
    String changeType,
    double correlationScore,
    long timeDeltaMinutes,
    Instant occurredAt) {}
