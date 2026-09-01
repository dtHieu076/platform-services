package com.workflowplatform.core.job.domain.valueobject;

public record JobPageRequest(int page, int pageSize) {
    public JobPageRequest {
        if (page < 1) {
            throw new IllegalArgumentException("JOB_PAGE_MUST_START_AT_ONE");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("JOB_PAGE_SIZE_OUT_OF_RANGE");
        }
    }
}
