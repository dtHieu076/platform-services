package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.FetchJobsView;
import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import java.util.List;

public final class FetchJobsViewMapper {
    private final ActivatedJobViewMapper activatedJobViewMapper;

    public FetchJobsViewMapper(ActivatedJobViewMapper activatedJobViewMapper) {
        this.activatedJobViewMapper = activatedJobViewMapper;
    }

    public FetchJobsView toView(List<ActivatedJob> jobs) {
        return new FetchJobsView(jobs.stream().map(activatedJobViewMapper::toView).toList(), jobs.size());
    }
}
