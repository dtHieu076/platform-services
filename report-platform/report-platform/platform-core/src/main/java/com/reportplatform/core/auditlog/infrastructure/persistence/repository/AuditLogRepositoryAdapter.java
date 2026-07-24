package com.reportplatform.core.auditlog.infrastructure.persistence.repository;

import com.reportplatform.core.auditlog.application.port.out.AuditLogRepository;
import com.reportplatform.core.auditlog.domain.model.AuditLog;
import com.reportplatform.core.auditlog.domain.model.AuditLogId;
import com.reportplatform.core.auditlog.infrastructure.persistence.mapper.AuditLogJpaMapper;

import java.util.Objects;
import java.util.Optional;

public final class AuditLogRepositoryAdapter implements AuditLogRepository {

    private final AuditLogSpringDataRepository springData;

    public AuditLogRepositoryAdapter(AuditLogSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<AuditLog> findById(AuditLogId id) {
        return springData.findById(id.value()).map(AuditLogJpaMapper::toDomain);
    }
    @Override public AuditLog save(AuditLog log) {
        return AuditLogJpaMapper.toDomain(springData.save(AuditLogJpaMapper.toJpa(log)));
    }
}
