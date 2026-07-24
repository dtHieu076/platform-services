package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.shared.domain.exception.ForbiddenException;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.UUID;

public class PermissionDeniedException extends RuntimeException implements ForbiddenException {
    private static final String CODE = "JOB_PERMISSION_DENIED";
    public PermissionDeniedException(TenantId tenantId, UUID definitionId) {
        super("Tenant " + tenantId + " has no EXECUTE permission on definition " + definitionId);
    }
    @Override public String errorCode() { return CODE; }
}
