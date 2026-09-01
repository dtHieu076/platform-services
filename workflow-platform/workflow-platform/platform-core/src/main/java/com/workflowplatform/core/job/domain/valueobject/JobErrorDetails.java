package com.workflowplatform.core.job.domain.valueobject;

public record JobErrorDetails(String value) {
    public static JobErrorDetails of(String value) {
        return new JobErrorDetails(value);
    }
}
