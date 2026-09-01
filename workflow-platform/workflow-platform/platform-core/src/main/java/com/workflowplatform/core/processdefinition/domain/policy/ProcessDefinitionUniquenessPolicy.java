package com.workflowplatform.core.processdefinition.domain.policy;

public final class ProcessDefinitionUniquenessPolicy {
    public void validateUnique(boolean exists) { if (exists) throw new IllegalStateException("DUPLICATE_BPMN_PROCESS_ID"); }
}
