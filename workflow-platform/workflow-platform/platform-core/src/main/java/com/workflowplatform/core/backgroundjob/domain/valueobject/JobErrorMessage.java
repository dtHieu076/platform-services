package com.workflowplatform.core.backgroundjob.domain.valueobject;

public record JobErrorMessage(String value) {
    public JobErrorMessage { if (value != null && value.length() > 4000) throw new IllegalArgumentException("JobErrorMessage too long"); }
    public static JobErrorMessage of(String value) { return new JobErrorMessage(value); }
}
