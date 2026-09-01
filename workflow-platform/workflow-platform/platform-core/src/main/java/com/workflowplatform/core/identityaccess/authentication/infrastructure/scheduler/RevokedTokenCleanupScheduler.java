package com.workflowplatform.core.identityaccess.authentication.infrastructure.scheduler;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import java.time.Instant;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Scheduler tự động dọn dẹp các token đã quá hạn khỏi bảng revoked_tokens để tối ưu dung lượng CSDL.
 */
public final class RevokedTokenCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(RevokedTokenCleanupScheduler.class);

    private final RevokedTokenRepositoryPort revokedTokens;
    private final AuthenticationClockPort clock;

    public RevokedTokenCleanupScheduler(
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationClockPort clock) {
        this.revokedTokens = Objects.requireNonNull(revokedTokens, "revokedTokens");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Scheduled(cron = "${platform.security.revoked-token-cleanup-cron:0 0 * * * *}")
    public void run() {
        Instant now = clock.now();
        int deletedCount = revokedTokens.deleteExpired(now);
        if (deletedCount > 0) {
            log.info("Dọn dẹp thành công {} bản ghi token hết hạn khỏi danh sách đen tại {}", deletedCount, now);
        }
    }
}