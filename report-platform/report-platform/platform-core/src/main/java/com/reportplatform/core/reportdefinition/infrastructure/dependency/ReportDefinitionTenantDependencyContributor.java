package com.reportplatform.core.reportdefinition.infrastructure.dependency;

import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;
import com.reportplatform.core.tenant.application.port.out.TenantDependencySnapshot;

import java.util.Objects;

/**
 * Contributor DESCRIBE-ONLY: report definition KHÔNG deactivate được, chỉ tham gia
 * chặn ở S4. deactivateActiveFor() giữ mặc định = 0 (không cascade ở force-archive).
 *
 * <p>Adapter (reportdefinition.infrastructure) implement port của tenant → đúng chiều
 * phụ thuộc (context phụ thuộc tenant qua application.port.out).
 */
public final class ReportDefinitionTenantDependencyContributor implements TenantDependencyContributor {

    private static final String TYPE = "REPORT_DEFINITION";

    private final ReportDefinitionSpringDataRepository springData;

    public ReportDefinitionTenantDependencyContributor(ReportDefinitionSpringDataRepository springData) {
        this.springData = Objects.requireNonNull(springData, "springData");
    }

    @Override
    public TenantDependencySnapshot describe(TenantId tenantId) {
        long count = springData.countByTenantId(tenantId.value());
        return new TenantDependencySnapshot(TYPE, count);
    }

    // deactivateActiveFor: dùng mặc định = 0 (definition không deactivate được).
}