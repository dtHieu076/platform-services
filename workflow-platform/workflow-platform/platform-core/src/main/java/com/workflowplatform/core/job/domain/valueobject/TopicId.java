package com.workflowplatform.core.job.domain.valueobject;

import java.util.UUID;

public record TopicId(UUID value) {
    public static TopicId of(UUID value) {
        return new TopicId(value);
    }
}
