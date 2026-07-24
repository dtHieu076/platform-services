package com.workflowplatform.core.auditlog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Repository for the append-only audit_logs table (UC-20, UC-51). */
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, java.util.UUID>,
                JpaSpecificationExecutor<AuditLogEntity>, AuditLogRepositoryCustom {
}
