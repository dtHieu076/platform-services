package com.workflowplatform.core.backgroundjob.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.application.port.in.BackgroundJobLifecycleUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.CancelBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.DownloadBackgroundJobLogUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.GetBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.ListBackgroundJobsUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobCreationRepository;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobItemQueryPort;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobProgressPort;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobQueryPort;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobRepositoryPort;
import com.workflowplatform.core.backgroundjob.application.port.out.CurrentActorEmailPort;
import com.workflowplatform.core.backgroundjob.application.usecase.BackgroundJobLifecycleUseCaseImpl;
import com.workflowplatform.core.backgroundjob.application.usecase.CancelBackgroundJobUseCaseImpl;
import com.workflowplatform.core.backgroundjob.application.usecase.CreateBackgroundJobUseCaseImpl;
import com.workflowplatform.core.backgroundjob.application.usecase.DownloadBackgroundJobLogUseCaseImpl;
import com.workflowplatform.core.backgroundjob.application.usecase.GetBackgroundJobUseCaseImpl;
import com.workflowplatform.core.backgroundjob.application.usecase.ListBackgroundJobsHandler;
import com.workflowplatform.core.backgroundjob.infrastructure.transaction.TransactionalBackgroundJobLifecycleUseCase;
import com.workflowplatform.core.backgroundjob.infrastructure.transaction.TransactionalCancelBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.infrastructure.transaction.TransactionalCreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.infrastructure.transaction.TransactionalDownloadBackgroundJobLogUseCase;
import com.workflowplatform.core.backgroundjob.infrastructure.transaction.TransactionalGetBackgroundJobUseCase;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BackgroundJobUseCaseConfig {

    @Bean
    public CreateBackgroundJobUseCase createBackgroundJobUseCase(
            BackgroundJobCreationRepository repository) {

        CreateBackgroundJobUseCase delegate = new CreateBackgroundJobUseCaseImpl(repository);

        return new TransactionalCreateBackgroundJobUseCase(delegate);
    }

    @Bean
    public GetBackgroundJobUseCase getBackgroundJobUseCase(
            BackgroundJobRepositoryPort repository,
            BackgroundJobProgressPort progress) {

        GetBackgroundJobUseCase delegate = new GetBackgroundJobUseCaseImpl(repository, progress);

        return new TransactionalGetBackgroundJobUseCase(delegate);
    }

    @Bean
    public CancelBackgroundJobUseCase cancelBackgroundJobUseCase(
            BackgroundJobRepositoryPort repository,
            CurrentActorEmailPort currentActorEmailPort,
            AuditLogWriter auditLogWriter,
            Clock clock) {

        CancelBackgroundJobUseCase delegate = new CancelBackgroundJobUseCaseImpl(
                repository,
                currentActorEmailPort,
                auditLogWriter,
                clock);

        return new TransactionalCancelBackgroundJobUseCase(delegate);
    }

    @Bean
    public DownloadBackgroundJobLogUseCase downloadBackgroundJobLogUseCase(
            BackgroundJobRepositoryPort repository,
            BackgroundJobItemQueryPort itemQueryPort) {

        DownloadBackgroundJobLogUseCase delegate = new DownloadBackgroundJobLogUseCaseImpl(
                repository,
                itemQueryPort);

        return new TransactionalDownloadBackgroundJobLogUseCase(delegate);
    }

    @Bean
    public BackgroundJobLifecycleUseCase backgroundJobLifecycleUseCase(
            BackgroundJobRepositoryPort repository,
            Clock clock) {
        BackgroundJobLifecycleUseCase delegate =
                new BackgroundJobLifecycleUseCaseImpl(repository, clock);
        return new TransactionalBackgroundJobLifecycleUseCase(delegate);
    }

}
