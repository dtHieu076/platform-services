package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record TopicId(UUID value) {
    public TopicId { Objects.requireNonNull(value, "TopicId"); }
    public static TopicId of(UUID value) { return new TopicId(value); }
}
