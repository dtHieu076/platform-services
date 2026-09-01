package com.workflowplatform.core.processinstance.domain.policy;

public final class StartProcessInstancePolicy {
    public void validate(boolean processActive, boolean authorized) { if (!processActive) throw new IllegalStateException("PROCESS_NOT_ACTIVE"); if (!authorized) throw new IllegalStateException("SERVICE_NOT_AUTHORIZED"); }
}
