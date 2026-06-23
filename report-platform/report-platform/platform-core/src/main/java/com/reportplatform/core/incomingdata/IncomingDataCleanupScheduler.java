package com.reportplatform.core.incomingdata;

import com.reportplatform.core.platformconfig.PlatformConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncomingDataCleanupScheduler {

    private static final String RETENTION_DAYS_CONFIG_KEY = "incomingdata.claimed-retention-days";
    private static final int DEFAULT_RETENTION_DAYS = 7;

    private final IncomingDataRepository incomingDataRepository;
    private final PlatformConfigService platformConfigService;

    /*
     * FUNCTION: IncomingDataCleanupScheduler.cleanupExpiredIncomingData() (hourly)
     *
     * CHANGED vs. original spec: deleteExpired() now only removes UNCLAIMED rows
     * (claimedByJob IS NULL AND expiresAt < now) — avoids deleting data that a
     * job still in RESOLVING_DATA may be racing to claim. Claimed rows are
     * handled separately by cleanupClaimedOldData().
     *
     * STEPS:
     * 1. Call incomingDataRepository.deleteExpired(Instant.now())
     * 2. Log count of deleted rows at INFO level
     *
     * EXCEPTIONS:
     * - None thrown — log and swallow any repository error to prevent scheduler
     * thread death
     */
    @Scheduled(cron = "0 0 * * * *") // Every hour
    @Transactional
    public void cleanupExpiredIncomingData() {
        try {
            int deleted = incomingDataRepository.deleteExpired(Instant.now());
            log.info("cleanupExpiredIncomingData: deleted {} unclaimed expired row(s)", deleted);
        } catch (Exception e) {
            log.error("cleanupExpiredIncomingData failed — will retry on next scheduled run", e);
        }
    }

    /*
     * FUNCTION: IncomingDataCleanupScheduler.cleanupClaimedOldData() (daily at 3
     * AM)
     *
     * CHANGED vs. original spec: retention period is now read from
     * PlatformConfigService ("incomingdata.claimed-retention-days"), falling
     * back to DEFAULT_RETENTION_DAYS (7) if not configured.
     *
     * STEPS:
     * 1. Resolve retentionDays via platformConfigService.getIntValue(key, null);
     * fallback to DEFAULT_RETENTION_DAYS if null
     * 2. Compute cutoff = Instant.now() - retentionDays days
     * 3. Call incomingDataRepository.deleteClaimedOlderThan(cutoff)
     * 4. Log count of deleted rows at INFO level
     *
     * EXCEPTIONS:
     * - None thrown — log and swallow any repository error to prevent scheduler
     * thread death
     */
    @Scheduled(cron = "0 0 3 * * *") // Daily at 3 AM
    @Transactional
    public void cleanupClaimedOldData() {
        try {
            Integer configuredDays = platformConfigService.getIntValue(RETENTION_DAYS_CONFIG_KEY, null);
            int retentionDays = configuredDays != null ? configuredDays : DEFAULT_RETENTION_DAYS;

            Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
            int deleted = incomingDataRepository.deleteClaimedOlderThan(cutoff);
            log.info("cleanupClaimedOldData: deleted {} claimed row(s) older than {} day(s) (cutoff={})",
                    deleted, retentionDays, cutoff);
        } catch (Exception e) {
            log.error("cleanupClaimedOldData failed — will retry on next scheduled run", e);
        }
    }
}