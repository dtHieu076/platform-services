package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.port.in.ListBackgroundJobsUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobQueryPort;
import com.workflowplatform.core.backgroundjob.application.query.ListBackgroundJobsQuery;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListBackgroundJobsHandler implements ListBackgroundJobsUseCase {
  private final BackgroundJobQueryPort query;

  public BackgroundJobPageView execute(ListBackgroundJobsQuery input) {
    return query.list(input);
  }
}
