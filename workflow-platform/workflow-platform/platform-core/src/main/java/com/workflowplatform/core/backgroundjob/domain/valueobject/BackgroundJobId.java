package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record BackgroundJobId(UUID value) {
    public BackgroundJobId { Objects.requireNonNull(value, "BackgroundJobId"); }
    public static BackgroundJobId of(UUID value) { return new BackgroundJobId(value); }
}
