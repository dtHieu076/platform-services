package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.reportdefinition.application.port.in.*;
import com.reportplatform.core.reportdefinition.application.port.out.*;
import com.reportplatform.core.reportdefinition.application.usecase.*;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReportDefinitionUseCaseConfig {

    @Bean
    CreateReportDefinitionUseCase createReportDefinitionUseCase(
            ReportDefinitionRepository r, TemplateSnapshotPort t, ReportDefinitionEventPublisher p) {
        return new TransactionalCreateReportDefinitionUseCase(
                new CreateReportDefinitionUseCaseImpl(r, t, p));
    }

    @Bean
    AddVersionUseCase addVersionUseCase(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                        ReportDefinitionEventPublisher p) {
        return new TransactionalAddVersionUseCase(new AddVersionUseCaseImpl(r, t, p));
    }

    @Bean
    PublishVersionUseCase publishVersionUseCase(ReportDefinitionRepository r,
                                                ReportDefinitionEventPublisher p) {
        return new TransactionalPublishVersionUseCase(new PublishVersionUseCaseImpl(r, p));
    }

    @Bean
    ArchiveVersionUseCase archiveVersionUseCase(ReportDefinitionRepository r) {
        return new TransactionalArchiveVersionUseCase(new ArchiveVersionUseCaseImpl(r));
    }

    @Bean
    UpdateDraftVersionUseCase updateDraftVersionUseCase(ReportDefinitionRepository r,
                                                       TemplateSnapshotPort t) {
        return new TransactionalUpdateDraftVersionUseCase(new UpdateDraftVersionUseCaseImpl(r, t));
    }

    @Bean
    RenameReportDefinitionUseCase renameReportDefinitionUseCase(ReportDefinitionRepository r) {
        return new TransactionalRenameReportDefinitionUseCase(new RenameReportDefinitionUseCaseImpl(r));
    }

    @Bean
    GetReportDefinitionUseCase getReportDefinitionUseCase(ReportDefinitionReadModel rm) {
        return new GetReportDefinitionUseCaseImpl(rm);
    }

    @Bean
    GetVersionUseCase getVersionUseCase(ReportDefinitionReadModel rm) {
        return new GetVersionUseCaseImpl(rm);
    }

    @Bean
    ListReportDefinitionsUseCase listReportDefinitionsUseCase(ReportDefinitionReadModel rm) {
        return new ListReportDefinitionsUseCaseImpl(rm);
    }
}
