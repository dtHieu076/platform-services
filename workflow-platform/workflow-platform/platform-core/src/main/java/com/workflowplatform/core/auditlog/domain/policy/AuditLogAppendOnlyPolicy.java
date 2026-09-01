package com.workflowplatform.core.auditlog.domain.policy;

import com.workflowplatform.core.auditlog.domain.model.AuditLog;
import java.util.Objects;

/**
 * Domain Policy xác thực tính toàn vẹn và nguyên tắc Chỉ-Ghi (APPEND-ONLY - BR-004).
 */
public final class AuditLogAppendOnlyPolicy {

    public void validateNew(AuditLog log) {
        Objects.requireNonNull(log, "AuditLog must not be null");
        Objects.requireNonNull(log.id(), "AuditLog ID must not be null");
        Objects.requireNonNull(log.actor(), "AuditActor must not be null");
        Objects.requireNonNull(log.action(), "AuditAction must not be null");
        Objects.requireNonNull(log.resource(), "AuditResource must not be null");
        Objects.requireNonNull(log.createdAt(), "CreatedAt timestamp must not be null");
    }
}