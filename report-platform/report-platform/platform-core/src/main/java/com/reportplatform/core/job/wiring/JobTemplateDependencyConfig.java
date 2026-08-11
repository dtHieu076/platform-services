package com.reportplatform.core.job.wiring;

import com.reportplatform.core.job.infrastructure.dependency.JobTemplateDependencyContributor;
import com.reportplatform.core.job.infrastructure.persistence.repository.ReportJobSpringDataRepository;
import com.reportplatform.core.template.application.port.out.TemplateDependencyContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cross-feature wiring: đăng ký contributor job cho TEMPLATE (US-047 S5). Tách riêng
 * khỏi JobAdapterConfig để không đụng các bean sẵn có.
 */
@Configuration
class JobTemplateDependencyConfig {
    @Bean
    TemplateDependencyContributor jobTemplateDependencyContributor(ReportJobSpringDataRepository sd) {
        return new JobTemplateDependencyContributor(sd);
    }
}
