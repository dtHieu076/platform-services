package com.reportplatform.core.job.application.port.out;

import java.util.UUID;

/**
 * US-044 #2 (observability) — ghi lại "field nào của definition version được FEED DATA"
 * khi render 1 job thành công. PA C: tách khỏi ReportJob aggregate. Z: implementation
 * ghi AFTER_COMMIT ở transaction riêng, fail-safe (lỗi ghi KHÔNG làm gãy render).
 *
 * <p>Pipeline chỉ gọi 1 dòng {@code record(...)}; chi tiết afterCommit/REQUIRES_NEW/eval
 * jsonPath nằm trong adapter (infrastructure).
 *
 * @param payloadJson data JSON Consumer gửi — giữ trong closure adapter, KHÔNG đưa vào domain event (§6 R13).
 */
public interface FieldUsageRecorderPort {
    void record(UUID jobId, UUID definitionId, UUID versionId, String payloadJson);
}
