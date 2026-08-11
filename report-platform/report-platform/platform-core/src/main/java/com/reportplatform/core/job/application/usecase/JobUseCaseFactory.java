package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.port.in.ProcessJobUseCase;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.job.application.port.out.FieldUsageRecorderPort;
import com.reportplatform.core.job.application.port.out.IncomingDataClaimPort;
import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.job.application.port.out.PermissionCheckPort;
import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.job.application.port.out.RenderEnginePort;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.port.out.ReportDefinitionLookupPort;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.port.out.ReportStoragePort;
import com.reportplatform.core.job.application.port.out.WebhookDeliveryPort;

/**
 * Factory PUBLIC — cầu nối wiring cho JobRenderPipeline (package-private).
 * §6 — POJO thuần. Thêm FieldUsageRecorderPort (US-044 #2) vào pipeline.
 */
public final class JobUseCaseFactory {
    private JobUseCaseFactory() {}

    public static SubmitReportUseCase createSubmitReport(
            ReportDefinitionLookupPort definitionLookup,
            PermissionCheckPort permissionCheck,
            QuotaPort quotaPort,
            RenderTimeoutProvider timeoutProvider,
            ReportJobRepository jobRepository,
            ReportResultRepository resultRepository,
            AsyncDispatcherPort asyncDispatcher,
            DownloadUrlPort downloadUrlPort,
            IncomingDataClaimPort incomingDataClaimPort,
            RenderEnginePort renderEnginePort,
            ReportStoragePort storagePort,
            JobEventPublisher publisher,
            FieldUsageRecorderPort fieldUsageRecorder) {
        JobRenderPipeline pipeline = new JobRenderPipeline(
                jobRepository, resultRepository, incomingDataClaimPort, renderEnginePort,
                storagePort, timeoutProvider, publisher, fieldUsageRecorder);
        return new SubmitReportUseCaseImpl(
                definitionLookup, permissionCheck, quotaPort, timeoutProvider,
                jobRepository, resultRepository, asyncDispatcher, downloadUrlPort, pipeline);
    }

    public static ProcessJobUseCase createProcessJob(
            ReportJobRepository jobRepository,
            ReportResultRepository resultRepository,
            IncomingDataClaimPort incomingDataClaimPort,
            RenderEnginePort renderEnginePort,
            ReportStoragePort storagePort,
            RenderTimeoutProvider timeoutProvider,
            JobEventPublisher publisher,
            WebhookDeliveryPort webhookPort,
            DownloadUrlPort downloadUrlPort,
            QuotaPort quotaPort,
            FieldUsageRecorderPort fieldUsageRecorder) {
        JobRenderPipeline pipeline = new JobRenderPipeline(
                jobRepository, resultRepository, incomingDataClaimPort, renderEnginePort,
                storagePort, timeoutProvider, publisher, fieldUsageRecorder);
        return new ProcessJobUseCaseImpl(
                jobRepository, resultRepository, pipeline, webhookPort,
                downloadUrlPort, quotaPort, timeoutProvider);
    }
}
