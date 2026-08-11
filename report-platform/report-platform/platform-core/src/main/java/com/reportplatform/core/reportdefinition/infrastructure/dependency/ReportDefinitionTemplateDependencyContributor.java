package com.reportplatform.core.reportdefinition.infrastructure.dependency;

import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;
import com.reportplatform.core.template.application.port.out.TemplateDependencyContributor;

import java.util.Objects;
import java.util.UUID;

/**
 * §8.1 cross-feature: reportdefinition implement port của template để template đếm
 * số Definition đang tham chiếu 1 template (US-047 S3). Đúng chiều phụ thuộc:
 * reportdefinition -> template (application.port.out).
 */
public final class ReportDefinitionTemplateDependencyContributor implements TemplateDependencyContributor {
    private static final String TYPE = "REPORT_DEFINITION";
    private final ReportDefinitionSpringDataRepository springData;

    public ReportDefinitionTemplateDependencyContributor(ReportDefinitionSpringDataRepository springData) {
        this.springData = Objects.requireNonNull(springData, "springData");
    }

    @Override public String dependencyType() { return TYPE; }

    @Override public long countReferences(UUID templateId) {
        return springData.countDefinitionsReferencingTemplate(templateId);
    }
}
