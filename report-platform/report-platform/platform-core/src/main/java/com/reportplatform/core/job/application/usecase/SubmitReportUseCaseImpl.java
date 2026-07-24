package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.command.SubmitReportCommand;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.job.application.port.out.PermissionCheckPort;
import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.port.out.ReportDefinitionLookupPort;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.view.SubmitResultView;
import com.reportplatform.core.job.domain.exception.PermissionDeniedException;
import com.reportplatform.core.job.domain.exception.QuotaExceededException;
import com.reportplatform.core.job.domain.model.ChannelResolved;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.ReportDefinitionVersionSnapshot;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.domain.model.ReportResult;
import com.reportplatform.core.job.domain.service.ChannelDecisionPolicy;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Duration;
import java.util.Objects;

/**
 * Orchestrator submit report — bước "vào" của toàn hệ thống.
 *
 * <p>Flow:
 * <ol>
 *   <li>Lookup PUBLISHED version của definition (cross-feature port).</li>
 *   <li>Check EXECUTE permission (cross-feature port).</li>
 *   <li>Acquire quota (throw nếu vượt).</li>
 *   <li>Resolve channel qua {@link ChannelDecisionPolicy} (domain service).</li>
 *   <li>Tạo aggregate ReportJob (SUBMITTED).</li>
 *   <li>SYNC → chạy pipeline ngay, trả downloadUrl + release quota.<br>
 *       ASYNC → dispatch Kafka, giữ quota (ProcessJob sẽ release khi xong).</li>
 * </ol>
 *
 * <p>Quota release rule:
 * <ul>
 *   <li>Trước khi tạo job (lookup/permission/decide fail) → release ngay (đã acquire).</li>
 *   <li>SYNC path → luôn release sau pipeline (completed hoặc failed).</li>
 *   <li>ASYNC path → KHÔNG release ở đây; {@code ProcessJobUseCase} release khi job kết thúc.</li>
 * </ul>
 *
 * <p>§6 R4 — POJO thuần. Transaction do decorator ở lượt 9 wrap.
 */
public final class SubmitReportUseCaseImpl implements SubmitReportUseCase {

    private final ReportDefinitionLookupPort definitionLookup;
    private final PermissionCheckPort permissionCheck;
    private final QuotaPort quotaPort;
    private final RenderTimeoutProvider timeoutProvider;
    private final ReportJobRepository jobRepository;
    private final ReportResultRepository resultRepository;
    private final AsyncDispatcherPort asyncDispatcher;
    private final DownloadUrlPort downloadUrlPort;
    private final JobRenderPipeline renderPipeline;

    private final ChannelDecisionPolicy channelDecisionPolicy = new ChannelDecisionPolicy();

    public SubmitReportUseCaseImpl(ReportDefinitionLookupPort definitionLookup,
                                   PermissionCheckPort permissionCheck,
                                   QuotaPort quotaPort,
                                   RenderTimeoutProvider timeoutProvider,
                                   ReportJobRepository jobRepository,
                                   ReportResultRepository resultRepository,
                                   AsyncDispatcherPort asyncDispatcher,
                                   DownloadUrlPort downloadUrlPort,
                                   JobRenderPipeline renderPipeline) {
        this.definitionLookup = Objects.requireNonNull(definitionLookup);
        this.permissionCheck = Objects.requireNonNull(permissionCheck);
        this.quotaPort = Objects.requireNonNull(quotaPort);
        this.timeoutProvider = Objects.requireNonNull(timeoutProvider);
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.resultRepository = Objects.requireNonNull(resultRepository);
        this.asyncDispatcher = Objects.requireNonNull(asyncDispatcher);
        this.downloadUrlPort = Objects.requireNonNull(downloadUrlPort);
        this.renderPipeline = Objects.requireNonNull(renderPipeline);
    }

    @Override
    public SubmitResultView execute(SubmitReportCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());
        CorrelationId correlationId = CorrelationId.of(cmd.correlationId());

        // 1. Lookup PUBLISHED version
        ReportDefinitionLookupPort.PublishedVersion pv = definitionLookup
                .findPublishedVersion(cmd.definitionId())
                .orElseThrow(() -> new PermissionDeniedException(tenantId, cmd.definitionId()));

        // 2. Permission check (owner hoặc share EXECUTE)
        if (!permissionCheck.canExecute(cmd.tenantId(), cmd.definitionId(), pv.ownerTenantId())) {
            throw new PermissionDeniedException(tenantId, cmd.definitionId());
        }

        // 3. Quota
        if (!quotaPort.tryAcquire(cmd.tenantId())) {
            throw new QuotaExceededException(tenantId, "job submission rate/concurrent/daily limit");
        }

        boolean quotaReleased = false;
        try {
            // 4. Resolve channel
            int requestedOrdinal = resolveRequestedOrdinal(cmd.channelOverride(), pv.channelDefaultOrdinal());
            long threshold = timeoutProvider.autoChannelThresholdBytes();
            // payloadBytes chưa biết chắc lúc submit (data có thể chưa push) → 0;
            // AUTO chủ yếu dựa complexity. Có thể tối ưu bằng cách lookup size từ incomingdata.
            ChannelResolved channelResolved = channelDecisionPolicy.decide(
                    requestedOrdinal, 0L, threshold, pv.complexityRank());

            // 5. Tạo snapshot + job
            ReportDefinitionVersionSnapshot snapshot = new ReportDefinitionVersionSnapshot(
                    pv.definitionId(), pv.versionId(), pv.versionNumber(),
                    pv.templateId(), pv.templateChecksum());
            int maxRetry = timeoutProvider.defaultMaxRetryAttempts();
            ReportJob job = ReportJob.submit(tenantId, cmd.consumerId(), snapshot, correlationId,
                    cmd.outputFormat(), channelResolved, maxRetry);
            jobRepository.save(job);

            // 6. Dispatch theo channel
            if (channelResolved.channel() == JobChannel.ASYNC) {
                asyncDispatcher.dispatch(job.id());
                // KHÔNG release quota — ProcessJob sẽ release khi job kết thúc.
                return new SubmitResultView(job.id().value(), JobChannel.ASYNC, job.status(), null);
            }

            // SYNC — chạy pipeline ngay
            try {
                ReportResult result = renderPipeline.run(job);
                DownloadUrlPort.PresignedUrl url = downloadUrlPort.presign(
                        result.storageRef().storageKey(),
                        Duration.ofSeconds(timeoutProvider.downloadUrlTtlSeconds()));
                ReportJob completed = jobRepository.findById(job.id()).orElse(job);
                return new SubmitResultView(job.id().value(), JobChannel.SYNC,
                        completed.status(), url.url());
            } finally {
                // SYNC: job đã kết thúc (completed hoặc failed) → release quota.
                quotaPort.release(cmd.tenantId());
                quotaReleased = true;
            }
        } catch (RuntimeException ex) {
            // Nếu fail TRƯỚC khi tạo job hoặc trước nhánh SYNC/ASYNC → release quota.
            if (!quotaReleased) {
                quotaPort.release(cmd.tenantId());
            }
            throw ex;
        }
    }

    private int resolveRequestedOrdinal(String override, int channelDefaultOrdinal) {
        if (override == null) return channelDefaultOrdinal;
        return switch (override.toUpperCase()) {
            case "SYNC" -> 0;
            case "ASYNC" -> 1;
            default -> channelDefaultOrdinal;
        };
    }
}
