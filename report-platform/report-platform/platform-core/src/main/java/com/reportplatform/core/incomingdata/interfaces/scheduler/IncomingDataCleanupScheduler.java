package com.reportplatform.core.incomingdata.interfaces.scheduler;

import com.reportplatform.core.incomingdata.application.command.PurgeExpiredCommand;
import com.reportplatform.core.incomingdata.application.port.in.PurgeExpiredIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.view.PurgeResultView;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * §6 R6 — Scheduler thuộc {@code interfaces/scheduler/}.
 * Mỏng — chỉ gọi UseCase, không có business logic.
 *
 * <p>Ràng buộc §7.5: có thể dùng @Component vì Scheduler là driving adapter
 * (Spring quản lý lifecycle @Scheduled). Không phải application layer.
 */
@Component
public class IncomingDataCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(IncomingDataCleanupScheduler.class);
    private static final int BATCH_SIZE = 500;

    private final PurgeExpiredIncomingDataUseCase purgeUseCase;

    public IncomingDataCleanupScheduler(PurgeExpiredIncomingDataUseCase purgeUseCase) {
        this.purgeUseCase = Objects.requireNonNull(purgeUseCase);
    }

    /** Chạy mỗi 5 phút. Cấu hình qua property {@code incoming-data.cleanup.cron} nếu cần. */
    @Scheduled(fixedDelayString = "${incoming-data.cleanup.fixed-delay-ms:300000}",
               initialDelayString = "${incoming-data.cleanup.initial-delay-ms:60000}")
    public void purgeExpired() {
        try {
            PurgeResultView result = purgeUseCase.execute(PurgeExpiredCommand.of(BATCH_SIZE));
            if (result.scannedCount() > 0) {
                log.info("Purged {}/{} expired IncomingData records",
                        result.purgedCount(), result.scannedCount());
            }
        } catch (RuntimeException ex) {
            log.error("Purge expired IncomingData failed", ex);
        }
    }
}
