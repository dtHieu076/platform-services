package com.workflowplatform.core.backgroundjob.application.result;

import java.time.Instant;
import java.util.UUID;

public record BackgroundJobItemView(
    UUID id,
    String itemKey,
    String status,
    String errorMessage,
    Instant processedAt
) {}
