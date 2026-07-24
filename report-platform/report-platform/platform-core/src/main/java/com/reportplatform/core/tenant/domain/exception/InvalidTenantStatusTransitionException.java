package com.reportplatform.core.tenant.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

public class InvalidTenantStatusTransitionException extends RuntimeException implements ConflictException {

    private static final String CODE = "TENANT_STATUS_TRANSITION_INVALID";

    public InvalidTenantStatusTransitionException(TenantId id, TenantStatus from, TenantStatus to) {
        super("Invalid tenant status transition for " + id + ": " + from + " -> " + to);
    }

    @Override
    public String errorCode() { return CODE; }
}
