package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.provider.application.port.in.GetProviderUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;
import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.reportdefinition.infrastructure.config.PlatformConfigBindingPolicyAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.messaging.ReportDefinitionEventPublisherAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionRepositoryAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;
import com.reportplatform.core.reportdefinition.infrastructure.provider.ProviderLookupAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.readmodel.ReportDefinitionReadModelAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.snapshot.TemplateSnapshotAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.tenantlookup.GetTenantStatusLookupAdapter;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class ReportDefinitionAdapterConfig {

    @Bean
    ReportDefinitionRepository reportDefinitionRepository(ReportDefinitionSpringDataRepository sd) {
        return new ReportDefinitionRepositoryAdapter(sd);
    }

    @Bean
    ReportDefinitionReadModel reportDefinitionReadModel(JdbcTemplate jdbc) {
        return new ReportDefinitionReadModelAdapter(jdbc);
    }

    @Bean
    ReportDefinitionEventPublisher reportDefinitionEventPublisher(ApplicationEventPublisher pub) {
        return new ReportDefinitionEventPublisherAdapter(pub);
    }

    @Bean
    TemplateSnapshotPort templateSnapshotPort(TemplateReadModel templateReadModel) {
        return new TemplateSnapshotAdapter(templateReadModel);
    }

    @Bean
    TenantStatusLookupPort reportDefinitionTenantStatusLookupPort(GetTenantUseCase getTenantUseCase) {
        return new GetTenantStatusLookupAdapter(getTenantUseCase);
    }

    @Bean
    BindingPolicyPort bindingPolicyPort(GetConfigUseCase getConfigUseCase) {
        return new PlatformConfigBindingPolicyAdapter(getConfigUseCase);
    }

    @Bean
    ProviderLookupPort providerLookupPort(GetProviderUseCase getProviderUseCase) {
        return new ProviderLookupAdapter(getProviderUseCase);
    }
}
