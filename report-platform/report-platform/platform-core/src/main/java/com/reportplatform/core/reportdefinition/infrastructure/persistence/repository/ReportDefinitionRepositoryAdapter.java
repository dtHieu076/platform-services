package com.reportplatform.core.reportdefinition.infrastructure.persistence.repository;

import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.mapper.ReportDefinitionJpaMapper;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.util.Objects;
import java.util.Optional;

public final class ReportDefinitionRepositoryAdapter implements ReportDefinitionRepository {
    private final ReportDefinitionSpringDataRepository springData;
    public ReportDefinitionRepositoryAdapter(ReportDefinitionSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }
    @Override public Optional<ReportDefinition> findById(ReportDefinitionId id) {
        return springData.findById(id.value()).map(ReportDefinitionJpaMapper::toDomain);
    }
    @Override public Optional<ReportDefinition> findByTenantAndId(TenantId tenantId, ReportDefinitionId id) {
        return springData.findByIdAndTenantId(id.value(), tenantId.value())
                .map(ReportDefinitionJpaMapper::toDomain);
    }
    @Override public Optional<ReportDefinition> findByTenantAndCode(TenantId tid, ReportCode c) {
        return springData.findByTenantIdAndReportCode(tid.value(), c.value())
                .map(ReportDefinitionJpaMapper::toDomain);
    }
    @Override public boolean existsByTenantAndCode(TenantId tid, ReportCode c) {
        return springData.existsByTenantIdAndReportCode(tid.value(), c.value());
    }
    @Override public ReportDefinition save(ReportDefinition d) {
        return ReportDefinitionJpaMapper.toDomain(springData.save(ReportDefinitionJpaMapper.toJpa(d)));
    }
}
