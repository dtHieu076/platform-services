package com.reportplatform.core.job.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.reportplatform.core.job.repository.ReportResultRepository;

@Component
@Slf4j
@RequiredArgsConstructor
public class ResultCleanupScheduler {

    private final ReportResultRepository reportResultRepository;
    // private final StorageService storageService;

    /*
     * FUNCTION: ResultCleanupScheduler.cleanupExpiredResults() [daily 2 AM]
     * 
     * STEPS:
     * 1. Call reportResultRepository.markExpired(Instant.now())
     * → bulk UPDATE report_result SET status='EXPIRED' WHERE ttl_expires_at < now
     * 2. Log count of rows updated at INFO level
     * (StorageService.delete() is comment-out — placeholder when infra is ready)
     * 
     * EXCEPTIONS:
     * - Log and swallow errors
     */
    @Scheduled(cron = "0 0 2 * * *") // Daily at 2 AM
    @Transactional
    public void cleanupExpiredResults() {
        throw new UnsupportedOperationException("pending");
    }
}
