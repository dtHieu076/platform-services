package com.workflowplatform.core.processinstance.domain.policy;

public final class ProcessInstanceScopePolicy {
    public void validateReadable(boolean allowed) { if (!allowed) throw new IllegalStateException("ACCESS_DENIED"); }
}
