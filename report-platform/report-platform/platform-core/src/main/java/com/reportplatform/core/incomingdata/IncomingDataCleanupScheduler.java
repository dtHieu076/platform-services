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

    /**
     * Tác vụ 1: Quét dọn các bản ghi dữ liệu tạm đã quá hạn sống mà không có Job
     * nào claim.
     * Chạy định kỳ mỗi giờ một lần (ví dụ: vào phút thứ 00 của mỗi giờ).
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanupExpiredIncomingData() {
        try {
            log.info("IncomingDataCleanupScheduler: Kích hoạt tác vụ dọn dẹp dữ liệu tạm hết hạn hằng giờ");

            // Xóa các bản ghi có claimed_by_job_id IS NULL và expires_at < now
            int deletedCount = incomingDataRepository.deleteExpired(Instant.now());

            log.info("IncomingDataCleanupScheduler: Đã dọn dẹp thành công {} bản ghi dữ liệu tạm rác hết hạn",
                    deletedCount);
        } catch (Exception e) {
            // Đảm bảo không bao giờ để ném ngoại lệ làm chết luồng chạy của bộ lập lịch
            log.error(
                    "IncomingDataCleanupScheduler: Lỗi dọn dẹp dữ liệu tạm hết hạn hằng giờ — tác vụ sẽ chạy lại ở chu kỳ kế tiếp",
                    e);
        }
    }

    /**
     * Tác vụ 2: Quét dọn các bản ghi dữ liệu lịch sử cũ đã được claim thành công
     * bởi các Job trước đây.
     * Chạy định kỳ vào lúc 3 giờ sáng mỗi ngày.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void cleanupClaimedOldData() {
        try {
            log.info("IncomingDataCleanupScheduler: Kích hoạt tác vụ dọn dẹp dữ liệu lịch sử cũ hằng ngày");

            // Đọc cấu hình số ngày lưu trữ lịch sử tối đa từ PlatformConfigService
            Integer configuredDays = platformConfigService.getIntValue(RETENTION_DAYS_CONFIG_KEY, null);
            int retentionDays = configuredDays != null ? configuredDays : DEFAULT_RETENTION_DAYS;

            // Tính toán mốc thời gian giới hạn (cutoff time)
            Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);

            // Xóa các dữ liệu đã claim bởi các Job đã hoàn thành trước thời điểm giới hạn
            int deletedCount = incomingDataRepository.deleteClaimedOlderThan(cutoff);

            log.info(
                    "IncomingDataCleanupScheduler: Đã dọn dẹp thành công {} bản ghi dữ liệu lịch sử cũ (retentionDays={} ngày, cutoff={})",
                    deletedCount, retentionDays, cutoff);
        } catch (Exception e) {
            log.error(
                    "IncomingDataCleanupScheduler: Lỗi dọn dẹp dữ liệu lịch sử cũ hằng ngày — tác vụ sẽ chạy lại ở chu kỳ kế tiếp",
                    e);
        }
    }
}