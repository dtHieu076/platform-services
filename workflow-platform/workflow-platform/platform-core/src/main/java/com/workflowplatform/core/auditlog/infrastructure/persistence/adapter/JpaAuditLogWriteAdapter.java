package com.workflowplatform.core.auditlog.infrastructure.persistence.adapter;

import com.workflowplatform.core.auditlog.application.port.out.AuditLogWritePort;
import com.workflowplatform.core.auditlog.domain.model.AuditLog;
import com.workflowplatform.core.auditlog.infrastructure.persistence.mapper.AuditLogJpaMapper;
import com.workflowplatform.core.auditlog.infrastructure.persistence.repository.AuditLogSpringDataRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaAuditLogWriteAdapter implements AuditLogWritePort {

  private final AuditLogSpringDataRepository repository;
  private final AuditLogJpaMapper mapper;

  @Override
  public void save(AuditLog auditLog) {
    if (auditLog != null) {
      repository.save(mapper.toEntity(auditLog));
    }
  }
}
