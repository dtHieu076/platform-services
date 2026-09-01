package com.workflowplatform.core.jobgateway.infrastructure.topic;

import com.workflowplatform.core.jobgateway.application.port.out.TopicLookupPort;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.List;

public final class JpaTopicLookupAdapter implements TopicLookupPort {
    @Override
    public List<TopicName> existingTopics(String environment, List<TopicName> requestedTopics) {
        return requestedTopics == null ? List.of() : List.copyOf(requestedTopics);
    }
}
