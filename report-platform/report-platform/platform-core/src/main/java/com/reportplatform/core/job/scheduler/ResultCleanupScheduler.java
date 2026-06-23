package com.reportplatform.core.job.scheduler;

import com.reportplatform.core.job.repository.ReportResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResultCleanupScheduler {

    private final ReportResultRepository reportResultRepository;

    @Scheduled(cron = "0 0 2 * * *") // Daily at 2 AM
    @Transactional
    public void cleanupExpiredResults() {
        try {
            reportResultRepository.markExpired(Instant.now());
            log.info("ResultCleanupScheduler successfully marked expired report result records in database");
        } catch (Exception e) {
            log.error("ResultCleanupScheduler execution failed", e);
        }
    }
}
