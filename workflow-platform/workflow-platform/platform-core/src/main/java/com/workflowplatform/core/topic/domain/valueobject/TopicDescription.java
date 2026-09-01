package com.workflowplatform.core.topic.domain.valueobject;

public record TopicDescription(String value) {
    public TopicDescription {
        if (value != null) {
            value = value.trim();
            if (value.length() > 1000) {
                throw new IllegalArgumentException("TOPIC_DESCRIPTION_TOO_LONG");
            }
        }
    }
    public static TopicDescription of(String value) { return value == null ? null : new TopicDescription(value); }
}
