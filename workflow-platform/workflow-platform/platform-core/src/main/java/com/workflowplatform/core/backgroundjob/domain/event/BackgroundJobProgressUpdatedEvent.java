package com.workflowplatform.core.backgroundjob.domain.event;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.domain.event.DomainEvent;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;

public record BackgroundJobProgressUpdatedEvent(
        UUID jobId,
        int processedCount,
        int totalCount,
        DomainEventMetadata metadata) implements DomainEvent {
    public BackgroundJobProgressUpdatedEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(metadata, "metadata");
        if (processedCount < 0 || totalCount < 0 || processedCount > totalCount) {
            throw new IllegalArgumentException("Invalid background-job progress");
        }
    }
}
