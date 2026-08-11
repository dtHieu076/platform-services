package com.reportplatform.core.template.wiring;

import com.reportplatform.core.platform.storage.S3StorageClient;
import com.reportplatform.core.template.application.port.out.JrxmlParserPort;
import com.reportplatform.core.template.application.port.out.JrxmlSecurityScannerPort;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.infrastructure.messaging.TemplateEventPublisherAdapter;
import com.reportplatform.core.template.infrastructure.parser.HardenedJrxmlSecurityScanner;
import com.reportplatform.core.template.infrastructure.parser.JasperJrxmlParserAdapter;
import com.reportplatform.core.template.infrastructure.persistence.repository.TemplateRepositoryAdapter;
import com.reportplatform.core.template.infrastructure.persistence.repository.TemplateSpringDataRepository;
import com.reportplatform.core.template.infrastructure.readmodel.TemplateReadModelAdapter;
import com.reportplatform.core.template.infrastructure.storage.S3TemplateStorageAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class TemplateAdapterConfig {
    @Bean
    TemplateRepository templateRepository(TemplateSpringDataRepository sd) {
        return new TemplateRepositoryAdapter(sd);
    }

    @Bean
    TemplateReadModel templateReadModel(JdbcTemplate jdbc) {
        return new TemplateReadModelAdapter(jdbc);
    }

    @Bean
    TemplateStoragePort templateStoragePort(S3StorageClient s3Client) {
        return new S3TemplateStorageAdapter(s3Client);
    }

    @Bean
    JrxmlParserPort jrxmlParserPort() {
        return new JasperJrxmlParserAdapter();
    }

    @Bean
    JrxmlSecurityScannerPort jrxmlSecurityScannerPort() {
        return new HardenedJrxmlSecurityScanner();
    }

    @Bean
    TemplateEventPublisher templateEventPublisher(ApplicationEventPublisher pub) {
        return new TemplateEventPublisherAdapter(pub);
    }
}