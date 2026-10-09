package com.workflowplatform.core.auditlog.infrastructure.persistence.repository;

import com.workflowplatform.core.auditlog.infrastructure.persistence.entity.AuditLogJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditLogSpringDataRepository
    extends JpaRepository<AuditLogJpaEntity, UUID>, JpaSpecificationExecutor<AuditLogJpaEntity> {}
