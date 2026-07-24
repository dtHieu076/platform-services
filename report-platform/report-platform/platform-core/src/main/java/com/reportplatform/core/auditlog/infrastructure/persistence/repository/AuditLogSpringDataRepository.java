package com.reportplatform.core.auditlog.infrastructure.persistence.repository;

import com.reportplatform.core.auditlog.infrastructure.persistence.entity.AuditLogJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogSpringDataRepository extends JpaRepository<AuditLogJpaEntity, UUID> {
}
