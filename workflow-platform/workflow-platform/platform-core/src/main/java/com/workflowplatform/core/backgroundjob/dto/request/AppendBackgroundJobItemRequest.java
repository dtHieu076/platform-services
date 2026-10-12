package com.workflowplatform.core.backgroundjob.dto.request;

import java.time.Instant;
import java.util.UUID;

public record AppendBackgroundJobItemRequest(
    UUID jobId, String itemKey, String status, String errorMessage, Instant processedAt) {}
