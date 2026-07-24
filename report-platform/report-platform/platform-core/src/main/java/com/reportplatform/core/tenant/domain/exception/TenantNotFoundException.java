package com.reportplatform.core.tenant.domain.exception;

import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class TenantNotFoundException extends RuntimeException implements NotFoundException {

    private static final String CODE = "TENANT_NOT_FOUND";

    public TenantNotFoundException(TenantId id) {
        super("Tenant not found: " + id);
    }

    public TenantNotFoundException(String tenantCode) {
        super("Tenant not found by code: " + tenantCode);
    }

    @Override
    public String errorCode() { return CODE; }
}
