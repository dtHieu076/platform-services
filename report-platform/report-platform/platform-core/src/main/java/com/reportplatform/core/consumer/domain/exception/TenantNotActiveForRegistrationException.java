package com.reportplatform.core.consumer.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;

import java.util.UUID;

/**
 * US-07 S3 [G1]: không thể đăng ký Consumer cho tenant KHÔNG ACTIVE
 * (SUSPENDED/ARCHIVED). Đây là thao tác quản trị của Admin → 409 Conflict
 * (trạng thái tenant không cho phép), KHÔNG phải 403 (không liên quan quyền admin).
 */
public class TenantNotActiveForRegistrationException extends RuntimeException implements ConflictException {
    private static final String CODE = "TENANT_NOT_ACTIVE_FOR_REGISTRATION";
    public TenantNotActiveForRegistrationException(UUID tenantId) {
        super("Không thể đăng ký Consumer cho tenant không hoạt động: " + tenantId);
    }
    @Override public String errorCode() { return CODE; }
}
