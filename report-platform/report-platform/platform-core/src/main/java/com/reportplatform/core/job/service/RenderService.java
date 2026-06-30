package com.reportplatform.core.job.service;

import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.jasper.JasperCompileService;
import com.reportplatform.core.infrastructure.jasper.JasperExportService;
import com.reportplatform.core.infrastructure.jasper.JasperFillService;
import com.reportplatform.core.infrastructure.storage.StorageService;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.entity.ReportResultEntity;
import com.reportplatform.core.job.entity.RetryAttemptEntity;
import com.reportplatform.core.job.repository.ReportResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class RenderService {

    @Autowired
    @Lazy
    private JobService jobService;

    private final ReportResultRepository reportResultRepository;
    private final JasperCompileService jasperCompileService;
    private final JasperFillService jasperFillService;
    private final JasperExportService jasperExportService;
    private final StorageService storageService;
    private final WebhookDeliveryService webhookDeliveryService;

    @Autowired
    @Lazy
    private RetryService retryService;

    @Transactional
    public void render(ReportJobEntity job) {
        jobService.transitionStatus(job, ReportJobEntity.JobStatus.RENDERING, JobStatusHistoryEntity.ActorType.SYSTEM,
                null);

        Object compiled;
        try {
            compiled = jasperCompileService.compile(job.getReportDefinitionVersion().getTemplate().getFileStorageKey());
        } catch (Exception e) {
            log.error("Jasper template compilation failed for job {}", job.getId(), e);
            jobService.transitionStatus(job, ReportJobEntity.JobStatus.FAILED, JobStatusHistoryEntity.ActorType.SYSTEM,
                    "Compilation failure: " + e.getMessage());
            return;
        }

        Object filled;
        try {
            filled = jasperFillService.fill(compiled, job.getResolvedDataPayload());
        } catch (Exception e) {
            log.error("Jasper report fill process failed for job {}", job.getId(), e);
            jobService.transitionStatus(job, ReportJobEntity.JobStatus.FAILED, JobStatusHistoryEntity.ActorType.SYSTEM,
                    "Fill execution failure: " + e.getMessage());
            return;
        }

        byte[] exportedBytes;
        String format = job.getReportDefinitionVersion().getDefaultOutputFormat();
        try {
            exportedBytes = jasperExportService.export(filled, format);
        } catch (Exception e) {
            log.error("Jasper rendering export to {} failed for job {}", format, job.getId(), e);
            jobService.transitionStatus(job, ReportJobEntity.JobStatus.FAILED, JobStatusHistoryEntity.ActorType.SYSTEM,
                    "Export failure: " + e.getMessage());
            return;
        }

        String storageKey = "results/" + job.getTenant().getId().toString() + "/" + job.getId().toString() + "."
                + format.toLowerCase();
        String tenantBucket = job.getTenant().getS3Bucket(); // Lấy bucket của tenant nếu cấu hình
        try {
            storageService.upload(tenantBucket, exportedBytes, storageKey,
                    "application/pdf".equalsIgnoreCase(format) ? "application/pdf" : "application/octet-stream");
        } catch (Exception e) {
            log.error("Storage upload failed for compiled result key {} of job {}", storageKey, job.getId(), e);
            retryService.scheduleRetry(job, RetryAttemptEntity.AttemptType.STORAGE_UPLOAD, e);
            return;
        }

        // Establish output TTL
        Integer ttlSeconds = job.getReportDefinitionVersion().getResultTtlSeconds();
        int effectiveTtl = ttlSeconds != null ? ttlSeconds : 86400; // Fallback to 24 hours

        ReportResultEntity result = ReportResultEntity.builder()
                .job(job)
                .storageKey(storageKey)
                .outputFormat(format)
                .fileSizeBytes((long) exportedBytes.length)
                .status(ReportResultEntity.ResultStatus.AVAILABLE)
                .ttlExpiresAt(Instant.now().plusSeconds(effectiveTtl))
                .build();

        result = reportResultRepository.save(result);
        job.setResultId(result.getId());

        jobService.transitionStatus(job, ReportJobEntity.JobStatus.SUCCESS, JobStatusHistoryEntity.ActorType.SYSTEM,
                null);

        // Fire webhook asynchronously
        webhookDeliveryService.sendWebhook(job);
    }
}
