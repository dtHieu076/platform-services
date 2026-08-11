package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.reportdefinition.infrastructure.dependency.ReportDefinitionTemplateDependencyContributor;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;
import com.reportplatform.core.template.application.port.out.TemplateDependencyContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cross-feature wiring: đăng ký contributor cho TEMPLATE (US-047). Tách riêng khỏi
 * ReportDefinitionAdapterConfig để không đụng các bean sẵn có.
 */
@Configuration
class ReportDefinitionTemplateDependencyConfig {
    @Bean
    TemplateDependencyContributor reportDefinitionTemplateDependencyContributor(
            ReportDefinitionSpringDataRepository sd) {
        return new ReportDefinitionTemplateDependencyContributor(sd);
    }
}
