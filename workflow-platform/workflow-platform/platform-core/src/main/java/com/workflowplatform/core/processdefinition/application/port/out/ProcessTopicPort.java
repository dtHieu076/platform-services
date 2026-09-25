package com.workflowplatform.core.processdefinition.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public interface ProcessTopicPort {

    List<ProcessTopicReference> synchronize(
            UUID environmentId,
            UUID processDefinitionId,
            UUID processDefinitionVersionId,
            List<BpmnParserPort.ParsedServiceTask> serviceTasks,
            Instant createdAt
    );

    record ProcessTopicReference(
            UUID topicId,
            String topicName,
            String elementId,
            String elementName
    ) {

        public ProcessTopicReference {
            Objects.requireNonNull(
                    topicId,
                    "topicId is required"
            );

            Objects.requireNonNull(
                    topicName,
                    "topicName is required"
            );

            Objects.requireNonNull(
                    elementId,
                    "elementId is required"
            );

            topicName = topicName.trim();
            elementId = elementId.trim();

            elementName = elementName == null
                    ? null
                    : elementName.trim();

            if (topicName.isBlank()) {
                throw new IllegalArgumentException(
                        "topicName must not be blank"
                );
            }

            if (elementId.isBlank()) {
                throw new IllegalArgumentException(
                        "elementId must not be blank"
                );
            }

            if (elementName != null
                    && elementName.isBlank()) {
                elementName = null;
            }
        }
    }
}