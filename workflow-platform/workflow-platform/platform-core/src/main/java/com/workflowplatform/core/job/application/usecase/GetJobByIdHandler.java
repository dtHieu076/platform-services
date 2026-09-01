package com.workflowplatform.core.job.application.usecase;

import com.workflowplatform.core.job.application.port.in.GetJobByIdUseCase;
import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.view.JobDetailView;
import java.util.Objects;

public final class GetJobByIdHandler implements GetJobByIdUseCase {
    private final JobEnvironmentPort environments;
    private final CurrentJobViewerPort currentViewer;
    private final JobScopeAuthorizationPort authorization;
    private final JobQueryPort jobs;

    public GetJobByIdHandler(
        JobEnvironmentPort environments,
        CurrentJobViewerPort currentViewer,
        JobScopeAuthorizationPort authorization,
        JobQueryPort jobs) {
        this.environments = environments;
        this.currentViewer = currentViewer;
        this.authorization = authorization;
        this.jobs = jobs;
    }

    @Override
    public JobDetailView execute(GetJobByIdQuery query) {
        Objects.requireNonNull(query.jobId(), "jobId");
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentViewer.platformAdmin();
        var scopedTeamIds = currentViewer.scopedTeamIds();
        authorization.requireReadableJobScope(platformAdmin, scopedTeamIds);
        return jobs.getById(environmentId, query, platformAdmin, scopedTeamIds).orElseThrow();
    }
}
