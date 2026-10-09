package com.workflowplatform.core.job.application.usecase;

import com.workflowplatform.core.job.application.port.in.LookupJobsUseCase;
import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.application.query.LookupJobsQuery;
import com.workflowplatform.core.job.application.view.JobLookupView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class LookupJobsHandler implements LookupJobsUseCase {

  private final JobEnvironmentPort environments;
  private final CurrentJobViewerPort currentViewer;
  private final JobScopeAuthorizationPort authorization;
  private final JobQueryPort jobs;

  @Override
  public List<JobLookupView> execute(LookupJobsQuery query) {
    var environmentId = environments.resolve(query.environment());
    var platformAdmin = currentViewer.platformAdmin();
    var scopedTeamIds = currentViewer.scopedTeamIds();
    authorization.requireReadableJobScope(platformAdmin, scopedTeamIds);
    return jobs.lookup(environmentId, query, platformAdmin, scopedTeamIds);
  }
}
