package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.TopicLookupPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class TopicLookupAdapter implements TopicLookupPort {
  public String topicName(UUID topicId) {
    return topicId == null ? null : topicId.toString();
  }
}
