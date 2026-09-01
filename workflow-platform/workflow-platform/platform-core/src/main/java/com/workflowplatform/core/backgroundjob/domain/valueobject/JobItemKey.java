package com.workflowplatform.core.backgroundjob.domain.valueobject;

public record JobItemKey(String value) {
    public JobItemKey { if (value != null && value.length() > 512) throw new IllegalArgumentException("JobItemKey too long"); }
    public static JobItemKey of(String value) { return new JobItemKey(value); }
}
