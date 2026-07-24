package com.reportplatform.core.job.interfaces.scheduler;

import com.reportplatform.core.job.infrastructure.persistence.entity.ReportResultJpaEntity;
import com.reportplatform.core.job.infrastructure.persistence.repository.ReportResultSpringDataRepository;
import com.reportplatform.core.platform.storage.S3StorageClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * §6 R6 — Scheduler dọn ReportResult hết hạn (expires_at < now):
 *  - Xoá file trên S3.
 *  - Xoá row DB.
 *
 * <p>Dùng SpringData repo + S3 client trực tiếp — thao tác kỹ thuật batch, thuộc interfaces.
 */
@Component
public class ResultCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(ResultCleanupScheduler.class);
    private static final int BATCH = 200;

    private final ReportResultSpringDataRepository resultRepository;
    private final S3StorageClient storageClient;

    public ResultCleanupScheduler(ReportResultSpringDataRepository resultRepository,
                                  S3StorageClient storageClient) {
        this.resultRepository = Objects.requireNonNull(resultRepository);
        this.storageClient = Objects.requireNonNull(storageClient);
    }

    @Scheduled(cron = "${report-job.result-cleanup.cron:0 0 * * * *}")   // hàng giờ
    @Transactional
    public void cleanupExpiredResults() {
        Instant now = Instant.now();
        List<ReportResultJpaEntity> all = resultRepository.findAll(PageRequest.of(0, BATCH)).getContent();
        int deleted = 0;
        for (ReportResultJpaEntity e : all) {
            if (e.getExpiresAt() != null && e.getExpiresAt().isBefore(now)) {
                try {
                    storageClient.deleteObject(e.getStorageKey());
                } catch (RuntimeException ex) {
                    log.warn("Failed to delete S3 object {}: {}", e.getStorageKey(), ex.getMessage());
                }
                resultRepository.deleteById(e.getId());
                deleted++;
            }
        }
        if (deleted > 0) log.info("Cleaned up {} expired report results", deleted);
    }
}
