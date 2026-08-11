package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.port.out.FieldUsageRecorderPort;
import com.reportplatform.core.job.application.port.out.IncomingDataClaimPort;
import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.job.application.port.out.RenderEnginePort;
import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.application.port.out.ReportStoragePort;
import com.reportplatform.core.job.domain.model.ReportDefinitionVersionSnapshot;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.domain.model.ReportResult;
import com.reportplatform.core.job.domain.model.ResultStorageRef;

import java.security.MessageDigest;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Helper package-private — orchestrate pipeline render 1 job. POJO thuần (§6 R2/R4).
 *
 * <p>US-044 #2 (PA C + Z): sau khi render THÀNH CÔNG (job.complete), gọi
 * {@link FieldUsageRecorderPort#record} 1 dòng. Recorder tự lo AFTER_COMMIT + REQUIRES_NEW
 * (fail-safe) — pipeline không biết chi tiết đó. Chỉ ghi cho job commit thành công (Z).
 */
final class JobRenderPipeline {
    private final ReportJobRepository jobRepository;
    private final ReportResultRepository resultRepository;
    private final IncomingDataClaimPort incomingDataClaimPort;
    private final RenderEnginePort renderEnginePort;
    private final ReportStoragePort storagePort;
    private final RenderTimeoutProvider timeoutProvider;
    private final JobEventPublisher publisher;
    private final FieldUsageRecorderPort fieldUsageRecorder;

    JobRenderPipeline(ReportJobRepository jobRepository,
                      ReportResultRepository resultRepository,
                      IncomingDataClaimPort incomingDataClaimPort,
                      RenderEnginePort renderEnginePort,
                      ReportStoragePort storagePort,
                      RenderTimeoutProvider timeoutProvider,
                      JobEventPublisher publisher,
                      FieldUsageRecorderPort fieldUsageRecorder) {
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.resultRepository = Objects.requireNonNull(resultRepository);
        this.incomingDataClaimPort = Objects.requireNonNull(incomingDataClaimPort);
        this.renderEnginePort = Objects.requireNonNull(renderEnginePort);
        this.storagePort = Objects.requireNonNull(storagePort);
        this.timeoutProvider = Objects.requireNonNull(timeoutProvider);
        this.publisher = Objects.requireNonNull(publisher);
        this.fieldUsageRecorder = Objects.requireNonNull(fieldUsageRecorder);
    }

    ReportResult run(ReportJob job) {
        ReportDefinitionVersionSnapshot snapshot = job.definitionSnapshot();
        try {
            // 1. resolve data
            job.startResolvingData();
            jobRepository.save(job);
            publisher.publishAll(job.pullDomainEvents());
            Optional<IncomingDataClaimPort.ClaimedData> claimed = incomingDataClaimPort.claim(
                    job.tenantId().value(), job.correlationId().value(), job.id().value());
            if (claimed.isEmpty()) {
                throw new IllegalStateException("No incoming data for correlationId="
                        + job.correlationId().value());
            }
            IncomingDataClaimPort.ClaimedData data = claimed.get();
            // 2. render
            job.startRendering();
            jobRepository.save(job);
            publisher.publishAll(job.pullDomainEvents());
            RenderEnginePort.RenderedReport rendered = renderEnginePort.render(
                    snapshot.templateId(), snapshot.templateChecksum(),
                    data.payloadJson(), job.outputFormat());
            // 3. upload
            String storageKey = storagePort.upload(job.id(), rendered.content(), rendered.contentType());
            String checksum = sha256(rendered.content());
            ResultStorageRef ref = new ResultStorageRef(
                    storageKey, rendered.content().length, rendered.contentType(), checksum);
            Instant expiresAt = Instant.now().plusSeconds(timeoutProvider.resultRetentionSeconds());
            ReportResult result = ReportResult.create(job.id(), ref, job.outputFormat(), expiresAt);
            resultRepository.save(result);
            // 4. consume + complete
            incomingDataClaimPort.markConsumed(data.incomingDataId());
            job.complete();
            jobRepository.save(job);
            publisher.publishAll(job.pullDomainEvents());
            // 5. US-044 #2 — ghi field-usage (Z: recorder tự hoãn tới AFTER_COMMIT, fail-safe).
            fieldUsageRecorder.record(
                    job.id().value(), snapshot.definitionId(), snapshot.versionId(),
                    data.payloadJson());
            return result;
        } catch (RuntimeException ex) {
            job.fail(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
            jobRepository.save(job);
            publisher.publishAll(job.pullDomainEvents());
            throw ex;
        }
    }

    private static String sha256(byte[] content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content);
            StringBuilder sb = new StringBuilder(64);
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
