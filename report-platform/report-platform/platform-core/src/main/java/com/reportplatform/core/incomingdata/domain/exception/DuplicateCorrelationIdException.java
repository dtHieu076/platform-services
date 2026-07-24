package com.reportplatform.core.incomingdata.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

/**
 * Idempotency: cùng tenantId + correlationId chỉ được tạo 1 lần trong TTL.
 */
public class DuplicateCorrelationIdException extends RuntimeException implements ConflictException {
    private static final String CODE = "INCOMING_DATA_CORRELATION_ID_DUPLICATED";
    public DuplicateCorrelationIdException(TenantId t, CorrelationId c) {
        super("Active IncomingData already exists for tenant " + t + " correlationId " + c);
    }
    @Override public String errorCode() { return CODE; }
}
