package com.reportplatform.core.auditlog.domain.exception;

import com.reportplatform.core.auditlog.domain.model.AuditLogId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;

public class AuditLogNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "AUDIT_LOG_NOT_FOUND";
    public AuditLogNotFoundException(AuditLogId id) { super("Audit log not found: " + id); }
    @Override public String errorCode() { return CODE; }
}
