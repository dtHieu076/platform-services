package com.workflowplatform.core.processdefinition.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TopicServiceAssignmentRequest(

        @NotBlank(message = "topicName is required")
        String topicName,

        @NotNull(message = "primaryServiceId is required")
        UUID primaryServiceId

) {
}