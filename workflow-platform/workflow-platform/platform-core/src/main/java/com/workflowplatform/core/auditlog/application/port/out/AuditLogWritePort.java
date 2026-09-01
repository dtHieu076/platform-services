package com.workflowplatform.core.auditlog.application.port.out;

import com.workflowplatform.core.auditlog.domain.model.AuditLog;

/**
 * Outbound Port lưu trữ Domain Aggregate AuditLog vào cơ sở dữ liệu.
 */
public interface AuditLogWritePort {

    void save(AuditLog auditLog);
}