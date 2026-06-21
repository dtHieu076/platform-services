package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class ResultCleanupScheduler {

    private final ReportResultRepository reportResultRepository;
    // private final StorageService storageService;

    @Scheduled(cron = "0 0 2 * * *") // Daily at 2 AM
    @Transactional
    public void cleanupExpiredResults() {
        throw new UnsupportedOperationException("pending");
    }
}
