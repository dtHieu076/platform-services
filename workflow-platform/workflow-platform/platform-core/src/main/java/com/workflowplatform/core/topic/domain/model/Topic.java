package com.workflowplatform.core.topic.domain.model;

import com.workflowplatform.core.topic.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.topic.domain.valueobject.TopicDescription;
import com.workflowplatform.core.topic.domain.valueobject.TopicId;
import com.workflowplatform.core.topic.domain.valueobject.TopicName;
import com.workflowplatform.core.topic.domain.valueobject.TopicStatus;
import java.time.Instant;

public record Topic(
    TopicId id,
    EnvironmentId environmentId,
    TopicName name,
    TopicDescription description,
    TopicStatus status,
    TopicConfig config,
    Instant createdAt,
    Instant updatedAt) {

    public Topic withConfig(TopicConfig nextConfig, Instant updatedAt) {
        return new Topic(id, environmentId, name, description, status, nextConfig, createdAt, updatedAt);
    }
}
