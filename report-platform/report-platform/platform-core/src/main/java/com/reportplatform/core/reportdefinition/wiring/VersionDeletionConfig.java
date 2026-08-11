package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.reportdefinition.application.port.in.DeleteVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.DefinitionUsagePort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.usecase.DeleteVersionUseCaseImpl;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalDeleteVersionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** US-012 S8 wiring — bean tách riêng, KHÔNG đụng ReportDefinitionUseCaseConfig. */
@Configuration
class VersionDeletionConfig {
    @Bean
    DeleteVersionUseCase deleteVersionUseCase(ReportDefinitionRepository repository,
                                              ReportDefinitionReadModel readModel,
                                              DefinitionUsagePort usagePort,
                                              ReportDefinitionEventPublisher publisher) {
        return new TransactionalDeleteVersionUseCase(
                new DeleteVersionUseCaseImpl(repository, readModel, usagePort, publisher));
    }
}
