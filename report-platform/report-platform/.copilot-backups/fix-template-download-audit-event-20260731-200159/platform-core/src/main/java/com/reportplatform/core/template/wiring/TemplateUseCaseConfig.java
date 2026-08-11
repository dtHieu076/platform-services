package com.reportplatform.core.template.wiring;
import com.reportplatform.core.template.application.port.in.ChangeTemplateStatusUseCase;
import com.reportplatform.core.template.application.port.in.DeleteTemplateUseCase;
import com.reportplatform.core.template.application.port.in.DownloadTemplateUseCase;
import com.reportplatform.core.template.application.port.in.GetTemplateUseCase;
import com.reportplatform.core.template.application.port.in.ListTemplatesUseCase;
import com.reportplatform.core.template.application.port.in.PublishTemplateVersionUseCase;
import com.reportplatform.core.template.application.port.in.TestRenderTemplateVersionUseCase;
import com.reportplatform.core.template.application.port.in.UpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.application.port.in.UploadTemplateUseCase;
import com.reportplatform.core.template.application.port.out.JrxmlParserPort;
import com.reportplatform.core.template.application.port.out.JrxmlSecurityScannerPort;
import com.reportplatform.core.template.application.port.out.TemplateDependencyContributor;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplatePublishPolicyPort;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.port.out.TemplateRenderPort;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.usecase.ChangeTemplateStatusUseCaseImpl;
import com.reportplatform.core.template.application.usecase.DeleteTemplateUseCaseImpl;
import com.reportplatform.core.template.application.usecase.DownloadTemplateUseCaseImpl;
import com.reportplatform.core.template.application.usecase.GetTemplateUseCaseImpl;
import com.reportplatform.core.template.application.usecase.ListTemplatesUseCaseImpl;
import com.reportplatform.core.template.application.usecase.PublishTemplateVersionUseCaseImpl;
import com.reportplatform.core.template.application.usecase.TestRenderTemplateVersionUseCaseImpl;
import com.reportplatform.core.template.application.usecase.UpdateTemplateMetadataUseCaseImpl;
import com.reportplatform.core.template.application.usecase.UploadTemplateUseCaseImpl;
import com.reportplatform.core.template.infrastructure.transaction.TransactionalChangeTemplateStatusUseCase;
import com.reportplatform.core.template.infrastructure.transaction.TransactionalDeleteTemplateUseCase;
import com.reportplatform.core.template.infrastructure.transaction.TransactionalPublishTemplateVersionUseCase;
import com.reportplatform.core.template.infrastructure.transaction.TransactionalTestRenderTemplateVersionUseCase;
import com.reportplatform.core.template.infrastructure.transaction.TransactionalUpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.infrastructure.transaction.TransactionalUploadTemplateUseCase;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.databind.ObjectMapper;
@Configuration
class TemplateUseCaseConfig {
    @Bean
    UploadTemplateUseCase uploadTemplateUseCase(TemplateRepository r, TemplateStoragePort s,
                                                JrxmlParserPort p, JrxmlSecurityScannerPort scanner,
                                                TemplateEventPublisher pub,
                                                @Value("${template.max-jrxml-size-bytes:5242880}") long maxBytes) {
        return new TransactionalUploadTemplateUseCase(
                new UploadTemplateUseCaseImpl(r, s, p, scanner, pub, maxBytes));
    }
    @Bean
    PublishTemplateVersionUseCase publishTemplateVersionUseCase(TemplateRepository r,
                                                                TemplateStoragePort s,
                                                                TemplateEventPublisher pub,
                                                                TemplatePublishPolicyPort policy) {
        return new TransactionalPublishTemplateVersionUseCase(
                new PublishTemplateVersionUseCaseImpl(r, s, pub, policy));
    }
    @Bean
    TestRenderTemplateVersionUseCase testRenderTemplateVersionUseCase(
            TemplateRepository r, TemplateRenderPort renderPort, ObjectMapper objectMapper,
            @Value("${template.test-render.timeout-seconds:30}") long timeoutSeconds,
            @Value("${template.test-render.max-sample-bytes:2097152}") long maxSampleBytes) {
        return new TransactionalTestRenderTemplateVersionUseCase(
                new TestRenderTemplateVersionUseCaseImpl(r, renderPort, objectMapper,
                        timeoutSeconds, maxSampleBytes));
    }
    @Bean
    UpdateTemplateMetadataUseCase updateTemplateMetadataUseCase(TemplateRepository r,
                                                               TemplateEventPublisher pub) {
        return new TransactionalUpdateTemplateMetadataUseCase(
                new UpdateTemplateMetadataUseCaseImpl(r, pub));
    }
    @Bean
    ChangeTemplateStatusUseCase changeTemplateStatusUseCase(TemplateRepository r,
                                                            TemplateEventPublisher pub) {
        return new TransactionalChangeTemplateStatusUseCase(
                new ChangeTemplateStatusUseCaseImpl(r, pub));
    }
    @Bean
    DeleteTemplateUseCase deleteTemplateUseCase(TemplateRepository r, TemplateStoragePort s,
                                                TemplateEventPublisher pub,
                                                List<TemplateDependencyContributor> dependencyContributors) {
        return new TransactionalDeleteTemplateUseCase(
                new DeleteTemplateUseCaseImpl(r, s, pub, dependencyContributors));
    }
    @Bean
    GetTemplateUseCase getTemplateUseCase(TemplateReadModel rm) {
        return new GetTemplateUseCaseImpl(rm);
    }
    @Bean
    ListTemplatesUseCase listTemplatesUseCase(TemplateReadModel rm) {
        return new ListTemplatesUseCaseImpl(rm);
    }
    @Bean
    DownloadTemplateUseCase downloadTemplateUseCase(TemplateRepository r,
            TemplateStoragePort s, TemplateEventPublisher publisher) {
        return new DownloadTemplateUseCaseImpl(r, s, publisher, templateEventPublisher);
    }
}
