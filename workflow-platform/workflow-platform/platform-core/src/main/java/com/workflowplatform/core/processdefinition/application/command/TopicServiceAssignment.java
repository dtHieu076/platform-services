package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

public record TopicServiceAssignment(
        String topicName,
        UUID primaryServiceId
) {

    public TopicServiceAssignment {
        Objects.requireNonNull(
                topicName,
                "topicName is required"
        );

        Objects.requireNonNull(
                primaryServiceId,
                "primaryServiceId is required"
        );

        topicName = topicName.trim();

        if (topicName.isBlank()) {
            throw new IllegalArgumentException(
                    "topicName must not be blank"
            );
        }
    }
}