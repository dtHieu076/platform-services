package com.reportplatform.core.auditlog.application.port.out;

import com.reportplatform.core.auditlog.domain.model.AuditLog;
import com.reportplatform.core.auditlog.domain.model.AuditLogId;

import java.util.Optional;

public interface AuditLogRepository {
    Optional<AuditLog> findById(AuditLogId id);
    AuditLog save(AuditLog log);
}
