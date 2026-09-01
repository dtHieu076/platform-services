package com.workflowplatform.core.processinstance.domain.policy;

public final class SuspendProcessInstancePolicy {
    public void validate(boolean ended) { if (ended) throw new IllegalStateException("INSTANCE_ALREADY_ENDED"); }
}
