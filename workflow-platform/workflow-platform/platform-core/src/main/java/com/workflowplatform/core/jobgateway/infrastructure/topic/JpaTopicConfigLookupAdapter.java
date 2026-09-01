package com.workflowplatform.core.jobgateway.infrastructure.topic;

import com.workflowplatform.core.jobgateway.application.port.out.TopicConfigLookupPort;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.Optional;

public final class JpaTopicConfigLookupAdapter implements TopicConfigLookupPort {
    @Override
    public Optional<JobTimeout> findJobTimeout(TopicName topicName, String environment) {
        return Optional.empty();
    }
}
