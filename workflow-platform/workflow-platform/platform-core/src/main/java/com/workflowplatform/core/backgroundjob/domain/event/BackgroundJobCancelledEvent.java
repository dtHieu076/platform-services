package com.workflowplatform.core.backgroundjob.domain.event;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.domain.event.DomainEvent;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;

public record BackgroundJobCancelledEvent(UUID jobId, String reason, DomainEventMetadata metadata)
        implements DomainEvent {
    public BackgroundJobCancelledEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(metadata, "metadata");
    }
}
