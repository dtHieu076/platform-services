package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;

/**
 * HTTP 429 semantics — nhưng dùng ConflictException marker (409) cho đơn giản.
 * Nếu muốn 429 riêng, thêm marker TooManyRequestsException ở shared. Tạm map 409.
 */
public class QuotaExceededException extends RuntimeException implements ConflictException {
    private static final String CODE = "JOB_QUOTA_EXCEEDED";
    public QuotaExceededException(TenantId tenantId, String detail) {
        super("Quota exceeded for tenant " + tenantId + ": " + detail);
    }
    @Override public String errorCode() { return CODE; }
}
