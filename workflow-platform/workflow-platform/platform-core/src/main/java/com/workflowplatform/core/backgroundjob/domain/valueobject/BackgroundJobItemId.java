package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record BackgroundJobItemId(UUID value) {
    public BackgroundJobItemId { Objects.requireNonNull(value, "BackgroundJobItemId"); }
    public static BackgroundJobItemId of(UUID value) { return new BackgroundJobItemId(value); }
}
