package com.reportplatform.core.template.application.port.out;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;
import java.util.Optional;

public interface TemplateRepository {
    Optional<ReportTemplate> findById(TemplateId id);
    Optional<ReportTemplate> findByTenantAndId(TenantId tenantId, TemplateId id);
    Optional<ReportTemplate> findByTenantAndCode(TenantId tenantId, TemplateCode code);
    boolean existsByTenantAndCode(TenantId tenantId, TemplateCode code);
    ReportTemplate save(ReportTemplate template);
    void delete(TemplateId id);
}
