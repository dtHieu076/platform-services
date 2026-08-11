package com.reportplatform.core.job.wiring;

import com.reportplatform.core.job.application.port.in.CancelJobUseCase;
import com.reportplatform.core.job.application.port.in.GetDownloadUrlUseCase;
import com.reportplatform.core.job.application.port.in.GetJobStatusUseCase;
import com.reportplatform.core.job.application.port.in.ListJobsUseCase;
import com.reportplatform.core.job.application.port.in.ManageDeadLetterUseCase;
import com.reportplatform.core.job.application.port.in.ProcessJobUseCase;
import com.reportplatform.core.job.application.port.in.RetryJobUseCase;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.DeadLetterRepository;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.job.application.port.out.FieldUsageRecorderPort;
import com.reportplatform.core.job.application.port.out.IncomingDataClaimPort;
import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.job.application.port.out.PermissionCheckPort;
import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.job.application.port.out.RenderEnginePort;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.port.out.ReportDefinitionLookupPort;
import com.reportplatform.core.job.application.port.out.ReportJobReadModel;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.port.out.ReportStoragePort;
import com.reportplatform.core.job.application.port.out.WebhookDeliveryPort;
import com.reportplatform.core.job.application.usecase.CancelJobUseCaseImpl;
import com.reportplatform.core.job.application.usecase.GetDownloadUrlUseCaseImpl;
import com.reportplatform.core.job.application.usecase.GetJobStatusUseCaseImpl;
import com.reportplatform.core.job.application.usecase.JobUseCaseFactory;
import com.reportplatform.core.job.application.usecase.ListJobsUseCaseImpl;
import com.reportplatform.core.job.application.usecase.ManageDeadLetterUseCaseImpl;
import com.reportplatform.core.job.application.usecase.RetryJobUseCaseImpl;
import com.reportplatform.core.job.infrastructure.transaction.TransactionalCancelJobUseCase;
import com.reportplatform.core.job.infrastructure.transaction.TransactionalManageDeadLetterUseCase;
import com.reportplatform.core.job.infrastructure.transaction.TransactionalProcessJobUseCase;
import com.reportplatform.core.job.infrastructure.transaction.TransactionalRetryJobUseCase;
import com.reportplatform.core.job.infrastructure.transaction.TransactionalSubmitReportUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wiring use case của job. SubmitReport/ProcessJob dùng JobUseCaseFactory (pipeline
 * package-private). US-044 #2: truyền thêm FieldUsageRecorderPort vào 2 use case đó.
 */
@Configuration
class JobUseCaseConfig {

    @Bean
    CancelJobUseCase cancelJobUseCase(ReportJobRepository jobRepo, JobEventPublisher publisher,
                                      QuotaPort quotaPort) {
        return new TransactionalCancelJobUseCase(
                new CancelJobUseCaseImpl(jobRepo, publisher, quotaPort));
    }

    @Bean
    RetryJobUseCase retryJobUseCase(ReportJobRepository jobRepo, JobEventPublisher publisher,
                                    AsyncDispatcherPort asyncDispatcher) {
        return new TransactionalRetryJobUseCase(
                new RetryJobUseCaseImpl(jobRepo, publisher, asyncDispatcher));
    }

    @Bean
    GetJobStatusUseCase getJobStatusUseCase(ReportJobReadModel readModel) {
        return new GetJobStatusUseCaseImpl(readModel);
    }

    @Bean
    GetDownloadUrlUseCase getDownloadUrlUseCase(ReportResultRepository resultRepo,
                                                DownloadUrlPort downloadUrlPort,
                                                RenderTimeoutProvider timeoutProvider) {
        return new GetDownloadUrlUseCaseImpl(resultRepo, downloadUrlPort, timeoutProvider);
    }

    @Bean
    ListJobsUseCase listJobsUseCase(ReportJobReadModel readModel) {
        return new ListJobsUseCaseImpl(readModel);
    }

    @Bean
    ManageDeadLetterUseCase manageDeadLetterUseCase(DeadLetterRepository deadLetterRepo,
                                                    ReportJobRepository jobRepo,
                                                    ReportJobReadModel readModel,
                                                    AsyncDispatcherPort asyncDispatcher) {
        return new TransactionalManageDeadLetterUseCase(
                new ManageDeadLetterUseCaseImpl(deadLetterRepo, jobRepo, readModel, asyncDispatcher));
    }

    @Bean
    SubmitReportUseCase submitReportUseCase(ReportDefinitionLookupPort definitionLookup,
                                            PermissionCheckPort permissionCheck,
                                            QuotaPort quotaPort,
                                            RenderTimeoutProvider timeoutProvider,
                                            ReportJobRepository jobRepo,
                                            ReportResultRepository resultRepo,
                                            AsyncDispatcherPort asyncDispatcher,
                                            DownloadUrlPort downloadUrlPort,
                                            IncomingDataClaimPort incomingDataClaimPort,
                                            RenderEnginePort renderEnginePort,
                                            ReportStoragePort storagePort,
                                            JobEventPublisher publisher,
                                            FieldUsageRecorderPort fieldUsageRecorder) {
        SubmitReportUseCase core = JobUseCaseFactory.createSubmitReport(
                definitionLookup, permissionCheck, quotaPort, timeoutProvider,
                jobRepo, resultRepo, asyncDispatcher, downloadUrlPort,
                incomingDataClaimPort, renderEnginePort, storagePort, publisher, fieldUsageRecorder);
        return new TransactionalSubmitReportUseCase(core);
    }

    @Bean
    ProcessJobUseCase processJobUseCase(ReportJobRepository jobRepo,
                                        ReportResultRepository resultRepo,
                                        IncomingDataClaimPort incomingDataClaimPort,
                                        RenderEnginePort renderEnginePort,
                                        ReportStoragePort storagePort,
                                        RenderTimeoutProvider timeoutProvider,
                                        JobEventPublisher publisher,
                                        WebhookDeliveryPort webhookPort,
                                        DownloadUrlPort downloadUrlPort,
                                        QuotaPort quotaPort,
                                        FieldUsageRecorderPort fieldUsageRecorder) {
        ProcessJobUseCase core = JobUseCaseFactory.createProcessJob(
                jobRepo, resultRepo, incomingDataClaimPort, renderEnginePort,
                storagePort, timeoutProvider, publisher, webhookPort, downloadUrlPort, quotaPort,
                fieldUsageRecorder);
        return new TransactionalProcessJobUseCase(core);
    }
}
