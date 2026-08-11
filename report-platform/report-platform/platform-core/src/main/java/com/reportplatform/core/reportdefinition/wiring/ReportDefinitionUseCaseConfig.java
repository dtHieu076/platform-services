package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.reportdefinition.application.port.in.AddVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ArchiveVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ChangeDefinitionStatusUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.CreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.DeprecateFieldUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.GetReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.GetVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ListReportDefinitionsUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.PublishVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.RenameReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.UpdateDraftVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;
import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.reportdefinition.application.usecase.AddVersionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.ArchiveVersionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.ChangeDefinitionStatusUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.CreateReportDefinitionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.DeprecateFieldUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.GetReportDefinitionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.GetVersionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.ListReportDefinitionsUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.PublishVersionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.RenameReportDefinitionUseCaseImpl;
import com.reportplatform.core.reportdefinition.application.usecase.UpdateDraftVersionUseCaseImpl;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalAddVersionUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalArchiveVersionUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalChangeDefinitionStatusUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalCreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalDeprecateFieldUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalPublishVersionUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalRenameReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.infrastructure.transaction.TransactionalUpdateDraftVersionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReportDefinitionUseCaseConfig {

    @Bean
    CreateReportDefinitionUseCase createReportDefinitionUseCase(
            ReportDefinitionRepository r, TemplateSnapshotPort t,
            TenantStatusLookupPort tenantStatusLookup, BindingPolicyPort bindingPolicy,
            ProviderLookupPort providerLookup, ReportDefinitionEventPublisher p) {
        return new TransactionalCreateReportDefinitionUseCase(
                new CreateReportDefinitionUseCaseImpl(r, t, tenantStatusLookup, bindingPolicy, providerLookup, p));
    }

    @Bean
    AddVersionUseCase addVersionUseCase(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                        BindingPolicyPort bindingPolicy, ProviderLookupPort providerLookup,
                                        ReportDefinitionEventPublisher p) {
        return new TransactionalAddVersionUseCase(
                new AddVersionUseCaseImpl(r, t, bindingPolicy, providerLookup, p));
    }

    @Bean
    PublishVersionUseCase publishVersionUseCase(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                                BindingPolicyPort bindingPolicy,
                                                ReportDefinitionEventPublisher p) {
        return new TransactionalPublishVersionUseCase(
                new PublishVersionUseCaseImpl(r, t, bindingPolicy, p));
    }

    @Bean
    ArchiveVersionUseCase archiveVersionUseCase(ReportDefinitionRepository r) {
        return new TransactionalArchiveVersionUseCase(new ArchiveVersionUseCaseImpl(r));
    }

    @Bean
    UpdateDraftVersionUseCase updateDraftVersionUseCase(ReportDefinitionRepository r,
                                                       TemplateSnapshotPort t,
                                                       BindingPolicyPort bindingPolicy,
                                                       ProviderLookupPort providerLookup) {
        return new TransactionalUpdateDraftVersionUseCase(
                new UpdateDraftVersionUseCaseImpl(r, t, bindingPolicy, providerLookup));
    }

    @Bean
    RenameReportDefinitionUseCase renameReportDefinitionUseCase(ReportDefinitionRepository r) {
        return new TransactionalRenameReportDefinitionUseCase(new RenameReportDefinitionUseCaseImpl(r));
    }

    @Bean
    ChangeDefinitionStatusUseCase changeDefinitionStatusUseCase(ReportDefinitionRepository r,
                                                                ReportDefinitionEventPublisher p) {
        return new TransactionalChangeDefinitionStatusUseCase(
                new ChangeDefinitionStatusUseCaseImpl(r, p));
    }

    @Bean
    DeprecateFieldUseCase deprecateFieldUseCase(ReportDefinitionRepository r,
                                                ReportDefinitionEventPublisher p) {
        return new TransactionalDeprecateFieldUseCase(new DeprecateFieldUseCaseImpl(r, p));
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
