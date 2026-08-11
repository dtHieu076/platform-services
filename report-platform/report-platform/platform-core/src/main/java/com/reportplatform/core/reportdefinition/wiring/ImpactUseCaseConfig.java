package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeDefinitionVersionImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeFieldImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeTemplateVersionImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateVersionLookupPort;
import com.reportplatform.core.reportdefinition.application.usecase.AnalyzeDefinitionVersionImpactUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.AnalyzeFieldImpactUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.AnalyzeTemplateVersionImpactUseCaseImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** US-044 use case beans. Read-only -> KHÔNG transactional. */
@Configuration
class ImpactUseCaseConfig {

    @Bean
    AnalyzeDefinitionVersionImpactUseCase analyzeDefinitionVersionImpactUseCase(DefinitionUsagePort usagePort) {
        return new AnalyzeDefinitionVersionImpactUseCaseImpl(usagePort);
    }

    @Bean
    AnalyzeTemplateVersionImpactUseCase analyzeTemplateVersionImpactUseCase(
            TemplateVersionLookupPort templateVersionLookup, DefinitionUsagePort usagePort) {
        return new AnalyzeTemplateVersionImpactUseCaseImpl(templateVersionLookup, usagePort);
    }

    @Bean
    AnalyzeFieldImpactUseCase analyzeFieldImpactUseCase(ReportDefinitionReadModel readModel,
                                                        DefinitionUsagePort usagePort) {
        return new AnalyzeFieldImpactUseCaseImpl(readModel, usagePort);
    }
}
