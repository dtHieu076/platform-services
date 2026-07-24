package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;

public class ResultNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "JOB_RESULT_NOT_FOUND";
    public ResultNotFoundException(JobId jobId) { super("ReportResult not found for job: " + jobId); }
    @Override public String errorCode() { return CODE; }
}
