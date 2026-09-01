package com.workflowplatform.core.topic.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record TopicConfigId(UUID value) {
    public TopicConfigId {
        Objects.requireNonNull(value, "topicConfigId");
    }
    public static TopicConfigId of(UUID value) { return new TopicConfigId(value); }
}
