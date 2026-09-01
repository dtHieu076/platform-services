package com.workflowplatform.core.auditlog.infrastructure.persistence.adapter;

import com.workflowplatform.core.auditlog.application.port.out.AuditLogWritePort;
import com.workflowplatform.core.auditlog.domain.model.AuditLog;
import com.workflowplatform.core.auditlog.infrastructure.persistence.mapper.AuditLogJpaMapper;
import com.workflowplatform.core.auditlog.infrastructure.persistence.repository.AuditLogSpringDataRepository;
import java.util.Objects;

public final class JpaAuditLogWriteAdapter implements AuditLogWritePort {

    private final AuditLogSpringDataRepository repository;
    private final AuditLogJpaMapper mapper;

    public JpaAuditLogWriteAdapter(AuditLogSpringDataRepository repository, AuditLogJpaMapper mapper) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public void save(AuditLog auditLog) {
        if (auditLog != null) {
            repository.save(mapper.toEntity(auditLog));
        }
    }
}