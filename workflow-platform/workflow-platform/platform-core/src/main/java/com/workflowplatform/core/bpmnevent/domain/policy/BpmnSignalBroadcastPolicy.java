package com.workflowplatform.core.bpmnevent.domain.policy;

import com.workflowplatform.core.bpmnevent.domain.model.BpmnSignalBroadcast;
import org.springframework.stereotype.Component;

@Component
public final class BpmnSignalBroadcastPolicy {
  public void validate(BpmnSignalBroadcast broadcast) {
    if (broadcast == null || broadcast.environmentId() == null || broadcast.name() == null) {
      throw new IllegalArgumentException("signal broadcast requires environment and name");
    }
  }
}
