package com.workflowplatform.core.jobgateway.domain.valueobject;

import java.util.Objects;

public record TopicName(String value) {
    public TopicName {
        Objects.requireNonNull(value, "topicName");
        value = value.trim();
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("invalid topicName");
        }
    }

    public static TopicName of(String value) {
        return new TopicName(value);
    }
}
