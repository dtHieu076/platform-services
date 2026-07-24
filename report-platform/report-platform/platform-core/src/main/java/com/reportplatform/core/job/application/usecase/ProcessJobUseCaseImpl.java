package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.command.ProcessJobCommand;
import com.reportplatform.core.job.application.port.in.ProcessJobUseCase;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.port.out.WebhookDeliveryPort;
import com.reportplatform.core.job.domain.exception.JobNotFoundException;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.domain.model.ReportResult;

import java.time.Duration;
import java.util.Objects;

/**
 * Xử lý job ASYNC (được Kafka consumer gọi). Chạy pipeline; sau đó gửi webhook
 * notification tới consumer. Cuối cùng release quota (vì submit ASYNC không release).
 *
 * <p>Nếu pipeline fail → job đã ở FAILED (do pipeline set). Ở đây quyết định retry
 * hay dead-letter KHÔNG làm trực tiếp — RetryScheduler (lượt 9) sẽ quét job FAILED
 * còn lượt retry và gọi RetryJobUseCase. Job hết lượt → scheduler chuyển dead-letter.
 * ProcessJob chỉ gửi webhook FAILED nếu không còn retry.
 */
public final class ProcessJobUseCaseImpl implements ProcessJobUseCase {

    private final ReportJobRepository jobRepository;
    private final ReportResultRepository resultRepository;
    private final JobRenderPipeline renderPipeline;
    private final WebhookDeliveryPort webhookPort;
    private final DownloadUrlPort downloadUrlPort;
    private final QuotaPort quotaPort;
    private final RenderTimeoutProvider timeoutProvider;

    public ProcessJobUseCaseImpl(ReportJobRepository jobRepository,
                                 ReportResultRepository resultRepository,
                                 JobRenderPipeline renderPipeline,
                                 WebhookDeliveryPort webhookPort,
                                 DownloadUrlPort downloadUrlPort,
                                 QuotaPort quotaPort,
                                 RenderTimeoutProvider timeoutProvider) {
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.resultRepository = Objects.requireNonNull(resultRepository);
        this.renderPipeline = Objects.requireNonNull(renderPipeline);
        this.webhookPort = Objects.requireNonNull(webhookPort);
        this.downloadUrlPort = Objects.requireNonNull(downloadUrlPort);
        this.quotaPort = Objects.requireNonNull(quotaPort);
        this.timeoutProvider = Objects.requireNonNull(timeoutProvider);
    }

    @Override
    public void execute(ProcessJobCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        JobId jobId = JobId.of(cmd.jobId());
        ReportJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));

        try {
            ReportResult result = renderPipeline.run(job);
            DownloadUrlPort.PresignedUrl url = downloadUrlPort.presign(
                    result.storageRef().storageKey(),
                    Duration.ofSeconds(timeoutProvider.downloadUrlTtlSeconds()));
            webhookPort.notifyCompleted(job.consumerId(), jobId, url.url());
            quotaPort.release(job.tenantId().value());
        } catch (RuntimeException ex) {
            // Pipeline đã set job FAILED. Reload để biết còn retry không.
            ReportJob failed = jobRepository.findById(jobId).orElse(job);
            if (!failed.canRetry()) {
                // Hết lượt — gửi webhook FAILED + release quota (retry scheduler sẽ dead-letter).
                webhookPort.notifyFailed(job.consumerId(), jobId,
                        failed.lastFailureReason() == null ? "render failed" : failed.lastFailureReason());
                quotaPort.release(job.tenantId().value());
            }
            // Nếu còn retry → giữ quota, RetryScheduler sẽ re-dispatch. Không rethrow để
            // Kafka consumer không redeliver (tránh double-process). Retry do scheduler chủ động.
        }
    }
}
