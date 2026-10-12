package com.workflowplatform.core.backgroundjob.dto.response;

import java.time.Instant;
import java.util.UUID;

public record BackgroundJobItemResponse(
    UUID id, String itemKey, String status, String errorMessage, Instant processedAt) {}
