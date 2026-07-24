package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.port.in.ProcessJobUseCase;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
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
 * Factory PUBLIC trong package {@code application.usecase} — cầu nối cho wiring.
 *
 * <p>{@link JobRenderPipeline} là helper package-private (ẩn khỏi ngoài package).
 * Wiring ({@code job.wiring}) ở package khác nên KHÔNG thể {@code new JobRenderPipeline(...)}.
 * Factory này (cùng package pipeline) tạo pipeline nội bộ và chỉ trả về **use case interface**
 * — pipeline không xuất hiện trong signature public nào.
 *
 * <p>§6 — POJO thuần: static method, không annotation Spring, không port field.
 *
 * <p>NOTE: File này thuộc application layer (lượt 8), được giao bổ sung ở lượt 9 do
 * phát sinh nhu cầu wiring. Giải nén vào cùng package {@code job/application/usecase/}.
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
            JobEventPublisher publisher) {

        JobRenderPipeline pipeline = new JobRenderPipeline(
                jobRepository, resultRepository, incomingDataClaimPort, renderEnginePort,
                storagePort, timeoutProvider, publisher);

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
            QuotaPort quotaPort) {

        JobRenderPipeline pipeline = new JobRenderPipeline(
                jobRepository, resultRepository, incomingDataClaimPort, renderEnginePort,
                storagePort, timeoutProvider, publisher);

        return new ProcessJobUseCaseImpl(
                jobRepository, resultRepository, pipeline, webhookPort,
                downloadUrlPort, quotaPort, timeoutProvider);
    }
}
