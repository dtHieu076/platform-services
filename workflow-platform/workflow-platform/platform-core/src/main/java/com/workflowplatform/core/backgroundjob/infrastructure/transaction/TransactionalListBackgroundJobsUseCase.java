package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.port.in.ListBackgroundJobsUseCase;
import com.workflowplatform.core.backgroundjob.application.query.ListBackgroundJobsQuery;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobPageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListBackgroundJobsUseCase implements ListBackgroundJobsUseCase { private final ListBackgroundJobsUseCase delegate; public TransactionalListBackgroundJobsUseCase(ListBackgroundJobsUseCase delegate){this.delegate=delegate;} @Transactional(readOnly=true) public BackgroundJobPageView execute(ListBackgroundJobsQuery input){return delegate.execute(input);} }
