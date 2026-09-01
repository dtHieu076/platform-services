package com.workflowplatform.core.topic.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record TopicId(UUID value) {
    public TopicId {
        Objects.requireNonNull(value, "topicId");
    }
    public static TopicId of(UUID value) { return new TopicId(value); }
}
