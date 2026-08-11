package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import java.util.UUID;

/** US-010 S8: tạo Definition cho tenant không ACTIVE. */
public class TenantNotActiveForDefinitionException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_TENANT_NOT_ACTIVE";
    public TenantNotActiveForDefinitionException(UUID tenantId) {
        super("Không thể tạo Report Definition cho tenant không hoạt động: " + tenantId);
    }
    @Override public String errorCode() { return CODE; }
}
