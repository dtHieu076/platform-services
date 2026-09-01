package com.workflowplatform.core.backgroundjob.domain.model;

import com.workflowplatform.core.backgroundjob.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record BackgroundJobItem(
    BackgroundJobItemId id,
    BackgroundJobId jobId,
    JobItemKey itemKey,
    BackgroundJobItemStatus status,
    JobErrorMessage errorMessage,
    Instant processedAt
) {
    public static BackgroundJobItem create(UUID jobId, String itemKey, String status, String errorMessage, Instant processedAt) {
        return new BackgroundJobItem(BackgroundJobItemId.of(UUID.randomUUID()), BackgroundJobId.of(jobId), JobItemKey.of(itemKey), new BackgroundJobItemStatus(status), JobErrorMessage.of(errorMessage), processedAt);
    }
}
