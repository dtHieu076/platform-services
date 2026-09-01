package com.workflowplatform.core.processinstance.domain.policy;

public final class ProcessInstanceStateTransitionPolicy {
    public void validateRunning(boolean ended) { if (ended) throw new IllegalStateException("INSTANCE_ALREADY_ENDED"); }
}
