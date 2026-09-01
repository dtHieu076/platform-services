package com.workflowplatform.core.job.domain.valueobject;

public record TopicName(String value) {
    public TopicName {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("TOPIC_NAME_TOO_LONG");
            }
        }
    }

    public static TopicName of(String value) {
        return new TopicName(value);
    }
}
