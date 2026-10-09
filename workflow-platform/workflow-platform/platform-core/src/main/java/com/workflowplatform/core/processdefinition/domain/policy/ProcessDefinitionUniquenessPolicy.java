package com.workflowplatform.core.processdefinition.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionUniquenessPolicy {
  public void validateUnique(boolean exists) {
    if (exists) throw new IllegalStateException("DUPLICATE_BPMN_PROCESS_ID");
  }
}
