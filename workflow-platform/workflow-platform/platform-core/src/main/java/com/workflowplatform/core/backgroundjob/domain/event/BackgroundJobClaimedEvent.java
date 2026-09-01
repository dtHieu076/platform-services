package com.workflowplatform.core.backgroundjob.domain.event;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.domain.event.DomainEvent;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;

public record BackgroundJobClaimedEvent(UUID jobId, String jobType, DomainEventMetadata metadata)
        implements DomainEvent {
    public BackgroundJobClaimedEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(jobType, "jobType");
        Objects.requireNonNull(metadata, "metadata");
    }
}
