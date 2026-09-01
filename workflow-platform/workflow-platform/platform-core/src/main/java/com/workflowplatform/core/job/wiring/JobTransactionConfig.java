package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.application.port.in.GetJobByIdUseCase;
import com.workflowplatform.core.job.application.port.in.ListJobsUseCase;
import com.workflowplatform.core.job.application.port.in.LookupJobsUseCase;
import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.job.application.port.out.JobQueryPort;
import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.application.usecase.GetJobByIdHandler;
import com.workflowplatform.core.job.application.usecase.ListJobsHandler;
import com.workflowplatform.core.job.application.usecase.LookupJobsHandler;
import com.workflowplatform.core.job.domain.policy.JobQueryPolicy;
import com.workflowplatform.core.job.infrastructure.transaction.TransactionalGetJobByIdUseCase;
import com.workflowplatform.core.job.infrastructure.transaction.TransactionalListJobsUseCase;
import com.workflowplatform.core.job.infrastructure.transaction.TransactionalLookupJobsUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobTransactionConfig {
    @Bean
    ListJobsUseCase listJobsUseCase(
        JobEnvironmentPort environments,
        CurrentJobViewerPort currentViewer,
        JobScopeAuthorizationPort authorization,
        JobQueryPort jobs,
        JobQueryPolicy queryPolicy) {
        return new TransactionalListJobsUseCase(new ListJobsHandler(environments, currentViewer, authorization, jobs, queryPolicy));
    }

    @Bean
    GetJobByIdUseCase getJobByIdUseCase(
        JobEnvironmentPort environments,
        CurrentJobViewerPort currentViewer,
        JobScopeAuthorizationPort authorization,
        JobQueryPort jobs) {
        return new TransactionalGetJobByIdUseCase(new GetJobByIdHandler(environments, currentViewer, authorization, jobs));
    }

    @Bean
    LookupJobsUseCase lookupJobsUseCase(
        JobEnvironmentPort environments,
        CurrentJobViewerPort currentViewer,
        JobScopeAuthorizationPort authorization,
        JobQueryPort jobs) {
        return new TransactionalLookupJobsUseCase(new LookupJobsHandler(environments, currentViewer, authorization, jobs));
    }
}
