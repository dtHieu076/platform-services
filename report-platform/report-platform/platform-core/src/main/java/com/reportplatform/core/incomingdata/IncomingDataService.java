package com.reportplatform.core.incomingdata;

import com.reportplatform.core.job.entity.ReportJobEntity;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IncomingDataService {

    private final IncomingDataRepository incomingDataRepository;

    /**
     * FUNCTION: IncomingDataService.save(IncomingDataEntity data)
     *
     * STEPS:
     * 1. Set receivedAt = Instant.now()
     * 2. Set expiresAt = Instant.now() + 1 hour (TTL for unclaimed data window)
     * 3. Save via incomingDataRepository.save(data) and return saved entity
     *
     * EXCEPTIONS:
     * - No BusinessException — duplicate (tenant, correlationId) surfaces as
     * DataIntegrityViolationException from the DB unique constraint; caller
     * decides.
     */
    @Transactional
    public IncomingDataEntity save(IncomingDataEntity data) {
        Instant now = Instant.now();
        data.setReceivedAt(now);
        data.setExpiresAt(now.plus(1, ChronoUnit.HOURS));
        return incomingDataRepository.save(data);
    }

    /**
     * FUNCTION: IncomingDataService.findWaitingByCorrelationId(UUID tenantId,
     * String correlationId)
     *
     * CHANGED vs. original spec: thêm tenantId để tránh trả nhầm dữ liệu khi
     * correlationId trùng giữa 2 tenant khác nhau.
     *
     * STEPS:
     * 1. Delegate to incomingDataRepository.findWaitingByCorrelationId(tenantId,
     * correlationId)
     * (repository already filters: tenant match AND claimedByJob IS NULL AND
     * expiresAt > now)
     * 2. Return the Optional result as-is
     *
     * EXCEPTIONS:
     * - None
     */
    public Optional<IncomingDataEntity> findWaitingByCorrelationId(UUID tenantId, String correlationId) {
        return incomingDataRepository.findWaitingByCorrelationId(tenantId, correlationId);
    }

    /**
     * FUNCTION: IncomingDataService.markResolved(UUID dataId, ReportJobEntity job)
     *
     * STEPS:
     * 1. Delegate to incomingDataRepository.markResolved(dataId, job)
     * (@Modifying bulk update, clearAutomatically+flushAutomatically enabled
     * to keep persistence context consistent)
     *
     * EXCEPTIONS:
     * - None — if dataId does not exist, the bulk update affects 0 rows silently;
     * caller (DataResolutionService) is responsible for verifying data existed
     * before calling this.
     */
    @Transactional
    public void markResolved(UUID dataId, ReportJobEntity job) {
        incomingDataRepository.markResolved(dataId, job);
    }
}

/*
 * Các điểm cần bạn lưu ý / xác nhận:
 * 
 * deleteExpired() / deleteClaimedOlderThan() đổi kiểu trả về void → int — tôi
 * đổi sang int (số dòng bị xoá) để log đúng số lượng, đúng như spec yêu cầu
 * "Log count of deleted rows". Spring Data JPA tự hỗ trợ @Modifying trả
 * int/long. File gốc khai báo void — đây là thay đổi chữ ký cần bạn xác nhận.
 * findWaitingByCorrelationId(UUID tenantId, String correlationId) — đổi chữ ký
 * như đã chốt. Ảnh hưởng dây chuyền: khi code DataResolutionService.resolve()
 * sau này (package job, chưa code), cần gọi
 * incomingDataService.findWaitingByCorrelationId(job.getTenant().getId(),
 * job.getCorrelationId()) thay vì chỉ truyền correlationId. Tôi sẽ nhớ áp dụng
 * khi đến lượt package job.
 * PlatformConfigService chưa được code (vẫn pending) —
 * IncomingDataCleanupScheduler compile được nhờ interface/chữ ký đã biết trước
 * (getIntValue(String key, UUID tenantId) → Integer), nhưng sẽ throw
 * UnsupportedOperationException khi chạy thật cho tới khi PlatformConfigService
 * được code xong. Đây là phụ thuộc "đợi" giống JwtTokenProvider ở
 * AdminUserService.
 * try-catch trong scheduler dùng catch (Exception e) — áp dụng cùng nguyên tắc
 * "fire-and-forget" đã thống nhất ở AuditLogService.record(): không bao giờ để
 * lỗi giết chết scheduler thread.
 * Chưa sửa ProviderService.pushData() (vấn đề #1: trùng lặp logic TTL) — vì
 * provider package nằm ngoài phạm vi hôm nay và chưa code. Tôi ghi chú lại để
 * khi tới lượt ProviderService, sẽ đổi STEP 7 của nó gọi
 * incomingDataService.save(...) thay vì tự build/save trực tiếp.
 */