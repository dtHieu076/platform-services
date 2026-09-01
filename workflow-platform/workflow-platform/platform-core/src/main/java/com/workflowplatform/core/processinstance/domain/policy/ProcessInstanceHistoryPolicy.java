package com.workflowplatform.core.processinstance.domain.policy;

public final class ProcessInstanceHistoryPolicy {
    public void validate(boolean allowed) { if (!allowed) throw new IllegalStateException("ACCESS_DENIED"); }
}
