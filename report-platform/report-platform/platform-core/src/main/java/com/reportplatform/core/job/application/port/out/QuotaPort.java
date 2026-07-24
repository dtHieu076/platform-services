package com.reportplatform.core.job.application.port.out;

import java.util.UUID;

/**
 * Port kiểm tra + tiêu thụ quota của tenant. Adapter dùng Redis (lượt 9).
 */
public interface QuotaPort {
    /** Thử tiêu thụ 1 slot job. Trả false nếu vượt quota (rate limit / concurrent / daily). */
    boolean tryAcquire(UUID tenantId);

    /** Trả slot khi job kết thúc (completed/failed/cancelled). */
    void release(UUID tenantId);
}
