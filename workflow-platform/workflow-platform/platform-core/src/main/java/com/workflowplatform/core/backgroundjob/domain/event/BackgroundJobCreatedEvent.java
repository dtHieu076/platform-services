package com.workflowplatform.core.backgroundjob.domain.event;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.domain.event.DomainEvent;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;

public record BackgroundJobCreatedEvent(UUID jobId, String jobType, DomainEventMetadata metadata)
        implements DomainEvent {
    public BackgroundJobCreatedEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(jobType, "jobType");
        Objects.requireNonNull(metadata, "metadata");
    }
}
