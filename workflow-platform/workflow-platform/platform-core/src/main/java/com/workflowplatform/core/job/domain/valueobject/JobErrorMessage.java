package com.workflowplatform.core.job.domain.valueobject;

public record JobErrorMessage(String value) {
    public JobErrorMessage {
        if (value != null && value.length() > 4000) {
            throw new IllegalArgumentException("JOB_ERROR_MESSAGE_TOO_LONG");
        }
    }

    public static JobErrorMessage of(String value) {
        return new JobErrorMessage(value);
    }
}
