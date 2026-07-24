package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class JobNotRetryableException extends RuntimeException implements ConflictException {
    private static final String CODE = "JOB_NOT_RETRYABLE";
    public JobNotRetryableException(JobId id, JobStatus status, String detail) {
        super("Job " + id + " cannot be retried (status=" + status + "): " + detail);
    }
    @Override public String errorCode() { return CODE; }
}
