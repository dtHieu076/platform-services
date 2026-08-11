package com.reportplatform.core.job.infrastructure.dependency;

import com.reportplatform.core.job.infrastructure.persistence.repository.ReportJobSpringDataRepository;
import com.reportplatform.core.template.application.port.out.TemplateDependencyContributor;

import java.util.Objects;
import java.util.UUID;

/**
 * §8.1 cross-feature: job implement port của template để template đếm số job lịch sử
 * tham chiếu 1 template (US-047 S5). job đã snapshot template_id nên phụ thuộc
 * job -> template là hợp lý, không tạo vòng.
 */
public final class JobTemplateDependencyContributor implements TemplateDependencyContributor {
    private static final String TYPE = "REPORT_JOB";
    private final ReportJobSpringDataRepository springData;

    public JobTemplateDependencyContributor(ReportJobSpringDataRepository springData) {
        this.springData = Objects.requireNonNull(springData, "springData");
    }

    @Override public String dependencyType() { return TYPE; }

    @Override public long countReferences(UUID templateId) {
        return springData.countByTemplateId(templateId);
    }
}
