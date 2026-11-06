package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;

public record LlmUsagePointResponse(Instant bucket, long calls, long invalid) {}
