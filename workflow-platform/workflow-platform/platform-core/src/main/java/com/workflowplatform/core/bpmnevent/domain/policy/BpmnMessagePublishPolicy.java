package com.workflowplatform.core.bpmnevent.domain.policy;

import com.workflowplatform.core.bpmnevent.domain.model.BpmnMessagePublication;
import org.springframework.stereotype.Component;

@Component
public final class BpmnMessagePublishPolicy {
  public void validate(BpmnMessagePublication publication) {
    if (publication == null || publication.environmentId() == null || publication.name() == null) {
      throw new IllegalArgumentException("message publication requires environment and name");
    }
  }
}
