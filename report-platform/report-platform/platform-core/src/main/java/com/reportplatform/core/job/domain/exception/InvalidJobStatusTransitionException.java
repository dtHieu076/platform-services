package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class InvalidJobStatusTransitionException extends RuntimeException implements ConflictException {
    private static final String CODE = "JOB_STATUS_TRANSITION_INVALID";
    public InvalidJobStatusTransitionException(JobId id, JobStatus from, JobStatus to) {
        super("Invalid job status transition for " + id + ": " + from + " -> " + to);
    }
    @Override public String errorCode() { return CODE; }
}
