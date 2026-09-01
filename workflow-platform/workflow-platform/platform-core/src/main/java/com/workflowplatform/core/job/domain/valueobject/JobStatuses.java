package com.workflowplatform.core.job.domain.valueobject;

import java.util.List;

public record JobStatuses(List<JobStatus> values) {
    public JobStatuses {
        values = values == null ? List.of() : List.copyOf(values);
    }
}
