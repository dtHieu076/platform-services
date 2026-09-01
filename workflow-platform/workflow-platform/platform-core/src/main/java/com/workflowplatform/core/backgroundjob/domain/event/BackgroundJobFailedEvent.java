package com.workflowplatform.core.backgroundjob.domain.event;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.domain.event.DomainEvent;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;

public record BackgroundJobFailedEvent(UUID jobId, String errorMessage, DomainEventMetadata metadata)
        implements DomainEvent {
    public BackgroundJobFailedEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(errorMessage, "errorMessage");
        Objects.requireNonNull(metadata, "metadata");
    }
}
