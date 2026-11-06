package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;

public record MttrPointResponse(Instant bucket, double avgMttrSeconds, long resolvedCount) {}
