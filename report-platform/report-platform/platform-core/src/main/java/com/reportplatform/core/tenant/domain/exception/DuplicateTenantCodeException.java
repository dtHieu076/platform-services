package com.reportplatform.core.tenant.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.tenant.domain.model.TenantCode;

public class DuplicateTenantCodeException extends RuntimeException implements ConflictException {

    private static final String CODE = "TENANT_CODE_DUPLICATED";

    public DuplicateTenantCodeException(TenantCode code) {
        super("Tenant code already exists: " + code);
    }

    @Override
    public String errorCode() { return CODE; }
}
