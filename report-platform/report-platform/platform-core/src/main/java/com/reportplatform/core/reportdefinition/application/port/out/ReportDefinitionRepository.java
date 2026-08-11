package com.reportplatform.core.reportdefinition.application.port.out;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.util.Optional;

public interface ReportDefinitionRepository {
    Optional<ReportDefinition> findById(ReportDefinitionId id);
    Optional<ReportDefinition> findByTenantAndId(TenantId tenantId, ReportDefinitionId id);
    Optional<ReportDefinition> findByTenantAndCode(TenantId tenantId, ReportCode reportCode);
    boolean existsByTenantAndCode(TenantId tenantId, ReportCode reportCode);
    ReportDefinition save(ReportDefinition definition);
}
