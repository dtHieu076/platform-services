package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class JobNotCancellableException extends RuntimeException implements ConflictException {
    private static final String CODE = "JOB_NOT_CANCELLABLE";
    public JobNotCancellableException(JobId id, JobStatus status) {
        super("Job " + id + " cannot be cancelled in status " + status);
    }
    @Override public String errorCode() { return CODE; }
}
