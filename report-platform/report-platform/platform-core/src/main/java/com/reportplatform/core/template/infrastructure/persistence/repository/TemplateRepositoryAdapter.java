package com.reportplatform.core.template.infrastructure.persistence.repository;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.infrastructure.persistence.mapper.TemplateJpaMapper;
import java.util.Objects;
import java.util.Optional;

public final class TemplateRepositoryAdapter implements TemplateRepository {
    private final TemplateSpringDataRepository springData;
    public TemplateRepositoryAdapter(TemplateSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }
    @Override public Optional<ReportTemplate> findById(TemplateId id) {
        return springData.findById(id.value()).map(TemplateJpaMapper::toDomain);
    }
    @Override public Optional<ReportTemplate> findByTenantAndId(TenantId tid, TemplateId id) {
        return springData.findByIdAndTenantId(id.value(), tid.value())
                .map(TemplateJpaMapper::toDomain);
    }
    @Override public Optional<ReportTemplate> findByTenantAndCode(TenantId tid, TemplateCode c) {
        return springData.findByTenantIdAndTemplateCode(tid.value(), c.value())
                .map(TemplateJpaMapper::toDomain);
    }
    @Override public boolean existsByTenantAndCode(TenantId tid, TemplateCode c) {
        return springData.existsByTenantIdAndTemplateCode(tid.value(), c.value());
    }
    @Override public ReportTemplate save(ReportTemplate t) {
        return TemplateJpaMapper.toDomain(springData.save(TemplateJpaMapper.toJpa(t)));
    }
    @Override public void delete(TemplateId id) {
        springData.deleteById(id.value());
    }
}
