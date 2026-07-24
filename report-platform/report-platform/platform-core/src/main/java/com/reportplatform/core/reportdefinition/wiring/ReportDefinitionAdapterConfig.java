package com.reportplatform.core.reportdefinition.wiring;

import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.infrastructure.messaging.ReportDefinitionEventPublisherAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionRepositoryAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.persistence.repository.ReportDefinitionSpringDataRepository;
import com.reportplatform.core.reportdefinition.infrastructure.readmodel.ReportDefinitionReadModelAdapter;
import com.reportplatform.core.reportdefinition.infrastructure.snapshot.TemplateSnapshotAdapter;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * §8.1 — Cross-feature bean {@code templateSnapshotPort} inject {@link TemplateReadModel}
 * (public read-side port của feature template). Đúng ranh giới: adapter (infrastructure của X)
 * gọi application port của Y.
 */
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
}
