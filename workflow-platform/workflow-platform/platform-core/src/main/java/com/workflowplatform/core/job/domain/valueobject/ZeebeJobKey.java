package com.workflowplatform.core.job.domain.valueobject;

public record ZeebeJobKey(Long value) {
    public ZeebeJobKey {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("ZEEBE_JOB_KEY_NEGATIVE");
        }
    }

    public static ZeebeJobKey of(Long value) {
        return new ZeebeJobKey(value);
    }
}
