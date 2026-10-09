package com.workflowplatform.core.job.application.usecase;

import com.workflowplatform.core.job.application.port.in.ListJobsUseCase;
import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.view.JobPageView;
import com.workflowplatform.core.job.domain.policy.JobQueryPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListJobsHandler implements ListJobsUseCase {

  private final JobEnvironmentPort environments;
  private final CurrentJobViewerPort currentViewer;
  private final JobScopeAuthorizationPort authorization;
  private final JobQueryPort jobs;
  private final JobQueryPolicy queryPolicy;

  @Override
  public JobPageView execute(ListJobsQuery query) {
    queryPolicy.validate(
        query.page(), query.pageSize(), query.sortBy(), query.sortDir(), query.statuses());
    var environmentId = environments.resolve(query.environment());
    var platformAdmin = currentViewer.platformAdmin();
    var scopedTeamIds = currentViewer.scopedTeamIds();
    authorization.requireReadableJobScope(platformAdmin, scopedTeamIds);
    return jobs.list(environmentId, query, platformAdmin, scopedTeamIds);
  }
}
