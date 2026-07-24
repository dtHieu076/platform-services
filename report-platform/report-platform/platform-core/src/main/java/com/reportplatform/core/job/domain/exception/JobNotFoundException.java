package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;

public class JobNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "JOB_NOT_FOUND";
    public JobNotFoundException(JobId id) { super("ReportJob not found: " + id); }
    @Override public String errorCode() { return CODE; }
}
