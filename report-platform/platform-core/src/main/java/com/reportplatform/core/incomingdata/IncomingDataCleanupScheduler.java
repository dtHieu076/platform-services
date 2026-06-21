package com.reportplatform.core.incomingdata;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncomingDataCleanupScheduler {

    private final IncomingDataRepository incomingDataRepository;

    @Scheduled(cron = "0 0 * * * *") // Every hour
    @Transactional
    public void cleanupExpiredIncomingData() {
        throw new UnsupportedOperationException("pending");
    }

    @Scheduled(cron = "0 0 3 * * *") // Daily at 3 AM
    @Transactional
    public void cleanupClaimedOldData() {
        throw new UnsupportedOperationException("pending");
    }
}
