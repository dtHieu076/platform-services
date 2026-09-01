package com.workflowplatform.core.processinstance.domain.policy;

public final class ResumeProcessInstancePolicy {
    public void validate(boolean suspended) { if (!suspended) throw new IllegalStateException("INSTANCE_NOT_SUSPENDED"); }
}
