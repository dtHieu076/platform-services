package com.workflowplatform.core.topic.domain.model;

import com.workflowplatform.core.topic.domain.valueobject.MaxRetryCount;
import com.workflowplatform.core.topic.domain.valueobject.RetryBackoffMillis;
import com.workflowplatform.core.topic.domain.valueobject.RetryTimeoutMillis;
import com.workflowplatform.core.topic.domain.valueobject.TopicConfigId;
import com.workflowplatform.core.topic.domain.valueobject.TopicId;
import java.time.Instant;
import java.util.UUID;

public record TopicConfig(
    TopicConfigId id,
    TopicId topicId,
    MaxRetryCount maxRetryCount,
    RetryBackoffMillis retryBackoffMillis,
    RetryTimeoutMillis retryTimeoutMillis,
    Instant updatedAt,
    UUID updatedBy) {

    public TopicConfig withRetryPolicy(MaxRetryCount maxRetries, RetryBackoffMillis backoff, RetryTimeoutMillis timeout, Instant updatedAt, UUID updatedBy) {
        return new TopicConfig(id, topicId, maxRetries, backoff, timeout, updatedAt, updatedBy);
    }
}
