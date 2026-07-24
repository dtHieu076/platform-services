package com.reportplatform.core.job.application.usecase;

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
 * Helper package-private — orchestrate pipeline render 1 job đã ở trạng thái SUBMITTED
 * (hoặc RESOLVING_DATA sau retry). KHÔNG phải use case interface; được SubmitReportService
 * và ProcessJobService gọi lại để tránh trùng lặp logic.
 *
 * <p>Đây là POJO thuần (§6 R2/R4) — nhận port qua constructor.
 *
 * <p>Pipeline:
 * 1. job.startResolvingData()
 * 2. claim incoming data theo correlationId
 * 3. job.startRendering()
 * 4. render engine → bytes
 * 5. upload storage → key
 * 6. tạo ReportResult (1-1)
 * 7. markConsumed incoming data
 * 8. job.complete()
 *
 * Nếu bất kỳ bước nào throw → caller bắt và gọi job.fail(reason).
 */
final class JobRenderPipeline {

    private final ReportJobRepository jobRepository;
    private final ReportResultRepository resultRepository;
    private final IncomingDataClaimPort incomingDataClaimPort;
    private final RenderEnginePort renderEnginePort;
    private final ReportStoragePort storagePort;
    private final RenderTimeoutProvider timeoutProvider;
    private final JobEventPublisher publisher;

    JobRenderPipeline(ReportJobRepository jobRepository,
                      ReportResultRepository resultRepository,
                      IncomingDataClaimPort incomingDataClaimPort,
                      RenderEnginePort renderEnginePort,
                      ReportStoragePort storagePort,
                      RenderTimeoutProvider timeoutProvider,
                      JobEventPublisher publisher) {
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.resultRepository = Objects.requireNonNull(resultRepository);
        this.incomingDataClaimPort = Objects.requireNonNull(incomingDataClaimPort);
        this.renderEnginePort = Objects.requireNonNull(renderEnginePort);
        this.storagePort = Objects.requireNonNull(storagePort);
        this.timeoutProvider = Objects.requireNonNull(timeoutProvider);
        this.publisher = Objects.requireNonNull(publisher);
    }

    /**
     * Chạy full pipeline cho job. Trả về ReportResult nếu thành công.
     * Nếu fail → job chuyển FAILED, ném lại RuntimeException để caller quyết định retry/deadletter.
     */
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

            return result;
        } catch (RuntimeException ex) {
            // fail job + persist; ném lại để caller xử lý retry/deadletter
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
