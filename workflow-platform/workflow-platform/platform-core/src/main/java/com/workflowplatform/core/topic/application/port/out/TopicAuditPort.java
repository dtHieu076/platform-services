package com.workflowplatform.core.topic.application.port.out;

import com.workflowplatform.core.topic.domain.model.Topic;
import java.util.UUID;

public interface TopicAuditPort {
    void recordConfigUpdated(UUID environmentId, Topic before, Topic after, String reason);
}
