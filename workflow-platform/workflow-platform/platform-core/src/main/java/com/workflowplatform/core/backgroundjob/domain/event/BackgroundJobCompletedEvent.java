package com.workflowplatform.core.backgroundjob.domain.event;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.domain.event.DomainEvent;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;

public record BackgroundJobCompletedEvent(UUID jobId, DomainEventMetadata metadata)
        implements DomainEvent {
    public BackgroundJobCompletedEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(metadata, "metadata");
    }
}
