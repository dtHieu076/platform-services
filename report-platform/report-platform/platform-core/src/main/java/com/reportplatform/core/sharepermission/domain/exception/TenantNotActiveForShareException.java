package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;

import java.util.UUID;

/** US-14 S3: grantee tenant không ACTIVE → 409. */
public class TenantNotActiveForShareException extends RuntimeException implements ConflictException {
    private static final String CODE = "TENANT_NOT_ACTIVE_FOR_SHARE";
    public TenantNotActiveForShareException(UUID tenantId) {
        super("Không thể cấp quyền cho tenant không hoạt động: " + tenantId);
    }
    @Override public String errorCode() { return CODE; }
}
