package com.workflowplatform.core.job.application.usecase;

import com.workflowplatform.core.job.application.port.in.ListJobsUseCase;
import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.view.JobPageView;
import com.workflowplatform.core.job.domain.policy.JobQueryPolicy;

public final class ListJobsHandler implements ListJobsUseCase {
    private final JobEnvironmentPort environments;
    private final CurrentJobViewerPort currentViewer;
    private final JobScopeAuthorizationPort authorization;
    private final JobQueryPort jobs;
    private final JobQueryPolicy queryPolicy;

    public ListJobsHandler(
        JobEnvironmentPort environments,
        CurrentJobViewerPort currentViewer,
        JobScopeAuthorizationPort authorization,
        JobQueryPort jobs,
        JobQueryPolicy queryPolicy) {
        this.environments = environments;
        this.currentViewer = currentViewer;
        this.authorization = authorization;
        this.jobs = jobs;
        this.queryPolicy = queryPolicy;
    }

    @Override
    public JobPageView execute(ListJobsQuery query) {
        queryPolicy.validate(query.page(), query.pageSize(), query.sortBy(), query.sortDir(), query.statuses());
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentViewer.platformAdmin();
        var scopedTeamIds = currentViewer.scopedTeamIds();
        authorization.requireReadableJobScope(platformAdmin, scopedTeamIds);
        return jobs.list(environmentId, query, platformAdmin, scopedTeamIds);
    }
}
