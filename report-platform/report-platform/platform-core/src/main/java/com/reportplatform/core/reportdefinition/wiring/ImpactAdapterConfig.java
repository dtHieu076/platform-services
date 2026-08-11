package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.job.application.port.out.JobUsageReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateVersionLookupPort;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;
import com.reportplatform.core.reportdefinition.infrastructure.templatelookup.TemplateVersionLookupAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.usage.DefinitionUsageAdapter;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** US-044 adapters (cross-feature). Tách config để không đụng ReportDefinitionAdapterConfig. */
@Configuration
class ImpactAdapterConfig {

    @Bean
    DefinitionUsagePort definitionUsagePort(JobUsageReadModel jobUsageReadModel,
                                            ReportDefinitionSpringDataRepository defRepo) {
        return new DefinitionUsageAdapter(jobUsageReadModel, defRepo);
    }

    @Bean
    TemplateVersionLookupPort templateVersionLookupPort(TemplateReadModel templateReadModel) {
        return new TemplateVersionLookupAdapter(templateReadModel);
    }
}
