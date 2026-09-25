package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public interface ServiceTopicGrantPort {

    void grantAll(
            UUID environmentId,
            List<ServiceTopicGrant> grants,
            UUID actorId
    );

    record ServiceTopicGrant(
            UUID serviceId,
            UUID topicId,
            String topicName
    ) {

        public ServiceTopicGrant {
            Objects.requireNonNull(
                    serviceId,
                    "serviceId is required"
            );

            Objects.requireNonNull(
                    topicId,
                    "topicId is required"
            );

            Objects.requireNonNull(
                    topicName,
                    "topicName is required"
            );

            topicName = topicName.trim();

            if (topicName.isBlank()) {
                throw new IllegalArgumentException(
                        "topicName must not be blank"
                );
            }
        }
    }
}