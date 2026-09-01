package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.List;

public interface TopicLookupPort {
    List<TopicName> existingTopics(String environment, List<TopicName> requestedTopics);
}
