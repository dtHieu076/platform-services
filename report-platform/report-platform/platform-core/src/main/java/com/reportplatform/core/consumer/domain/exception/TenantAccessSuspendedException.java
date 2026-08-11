package com.reportplatform.core.consumer.domain.exception;

import com.reportplatform.core.shared.domain.exception.ForbiddenException;

import java.util.UUID;

/**
 * Key hợp lệ nhưng tenant KHÔNG ACTIVE (SUSPENDED/ARCHIVED) → 403 (US-03 S4).
 * Khác InvalidConsumerApiKeyException (401): ở đây đã xác thực được danh tính.
 */
public class TenantAccessSuspendedException extends RuntimeException implements ForbiddenException {
    private static final String CODE = "TENANT_ACCESS_SUSPENDED";
    public TenantAccessSuspendedException(UUID tenantId) {
        super("Tenant đang bị khóa hoặc không hoạt động: " + tenantId);
    }
    @Override public String errorCode() { return CODE; }
}
