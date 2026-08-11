package com.reportplatform.core.provider.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;

import java.util.UUID;

/**
 * US-10 S4 [G1]: không thể đăng ký Provider cho tenant KHÔNG ACTIVE
 * (SUSPENDED/ARCHIVED). Thao tác quản trị của Admin → 409 Conflict.
 */
public class TenantNotActiveForRegistrationException extends RuntimeException implements ConflictException {
    private static final String CODE = "TENANT_NOT_ACTIVE_FOR_REGISTRATION";
    public TenantNotActiveForRegistrationException(UUID tenantId) {
        super("Không thể đăng ký Provider cho tenant không hoạt động: " + tenantId);
    }
    @Override public String errorCode() { return CODE; }
}
