package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.Optional;

public interface TopicConfigLookupPort {
    Optional<JobTimeout> findJobTimeout(TopicName topicName, String environment);
}
