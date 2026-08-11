package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.job.application.command.SubmitReportCommand;
import com.reportplatform.core.job.application.port.in.SubmitReportUseCase;
import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.job.application.port.out.PermissionCheckPort;
import com.reportplatform.core.job.application.port.out.QuotaPort;
import com.reportplatform.core.job.application.port.out.ReportDefinitionLookupPort;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.view.SubmitResultView;
import com.reportplatform.core.job.domain.exception.PermissionDeniedException;
import com.reportplatform.core.job.domain.exception.QuotaExceededException;
import com.reportplatform.core.job.domain.exception.VersionNotPinnableException;
import com.reportplatform.core.job.domain.model.ChannelResolved;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.ReportDefinitionVersionSnapshot;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.domain.model.ReportResult;
import com.reportplatform.core.job.domain.service.ChannelDecisionPolicy;

import java.time.Duration;
import java.util.Objects;

/**
 * Orchestrator submit report. US-012 S2: nếu Consumer pin version (cmd.version != null),
 * lookup đúng version đó (A1: PUBLISHED/ARCHIVED); pin sai -> VersionNotPinnableException (B1).
 * Không pin -> PUBLISHED mới nhất (hành vi cũ). Cờ explicitVersionPin gắn vào ReportJob (Cách A).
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

        // 1. Lookup version: pin (US-012 S2) hoặc PUBLISHED mới nhất.
        boolean explicitVersionPin = cmd.version() != null;
        ReportDefinitionLookupPort.PublishedVersion pv;
        if (explicitVersionPin) {
            pv = definitionLookup.findVersion(cmd.definitionId(), cmd.version())
                    .orElseThrow(() -> new VersionNotPinnableException(cmd.definitionId(), cmd.version()));  // B1
        } else {
            pv = definitionLookup.findPublishedVersion(cmd.definitionId())
                    .orElseThrow(() -> new PermissionDeniedException(tenantId, cmd.definitionId()));
        }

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
            ChannelResolved channelResolved = channelDecisionPolicy.decide(
                    requestedOrdinal, 0L, threshold, pv.complexityRank());
            // 5. Tạo snapshot + job (gắn cờ pin — Cách A)
            ReportDefinitionVersionSnapshot snapshot = new ReportDefinitionVersionSnapshot(
                    pv.definitionId(), pv.versionId(), pv.versionNumber(),
                    pv.templateId(), pv.templateChecksum());
            int maxRetry = timeoutProvider.defaultMaxRetryAttempts();
            ReportJob job = ReportJob.submit(tenantId, cmd.consumerId(), snapshot, explicitVersionPin,
                    correlationId, cmd.outputFormat(), channelResolved, maxRetry);
            jobRepository.save(job);
            // 6. Dispatch theo channel
            if (channelResolved.channel() == JobChannel.ASYNC) {
                asyncDispatcher.dispatch(job.id());
                return new SubmitResultView(job.id().value(), JobChannel.ASYNC, job.status(), null);
            }
            try {
                ReportResult result = renderPipeline.run(job);
                DownloadUrlPort.PresignedUrl url = downloadUrlPort.presign(
                        result.storageRef().storageKey(),
                        Duration.ofSeconds(timeoutProvider.downloadUrlTtlSeconds()));
                ReportJob completed = jobRepository.findById(job.id()).orElse(job);
                return new SubmitResultView(job.id().value(), JobChannel.SYNC,
                        completed.status(), url.url());
            } finally {
                quotaPort.release(cmd.tenantId());
                quotaReleased = true;
            }
        } catch (RuntimeException ex) {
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
