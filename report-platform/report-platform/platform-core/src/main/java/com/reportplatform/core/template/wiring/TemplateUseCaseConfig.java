package com.reportplatform.core.template.wiring;

import com.reportplatform.core.template.application.port.in.*;
import com.reportplatform.core.template.application.port.out.*;
import com.reportplatform.core.template.application.usecase.*;
import com.reportplatform.core.template.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TemplateUseCaseConfig {

    @Bean
    UploadTemplateUseCase uploadTemplateUseCase(TemplateRepository r, TemplateStoragePort s,
                                                JrxmlParserPort p, TemplateEventPublisher pub) {
        return new TransactionalUploadTemplateUseCase(new UploadTemplateUseCaseImpl(r, s, p, pub));
    }

    @Bean
    ReplaceTemplateContentUseCase replaceTemplateContentUseCase(TemplateRepository r,
                                                                TemplateStoragePort s,
                                                                JrxmlParserPort p,
                                                                TemplateEventPublisher pub) {
        return new TransactionalReplaceTemplateContentUseCase(
                new ReplaceTemplateContentUseCaseImpl(r, s, p, pub));
    }

    @Bean
    UpdateTemplateMetadataUseCase updateTemplateMetadataUseCase(TemplateRepository r) {
        return new TransactionalUpdateTemplateMetadataUseCase(new UpdateTemplateMetadataUseCaseImpl(r));
    }

    @Bean
    DeleteTemplateUseCase deleteTemplateUseCase(TemplateRepository r, TemplateStoragePort s,
                                                TemplateEventPublisher pub) {
        return new TransactionalDeleteTemplateUseCase(new DeleteTemplateUseCaseImpl(r, s, pub));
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
    DownloadTemplateUseCase downloadTemplateUseCase(TemplateRepository r, TemplateStoragePort s) {
        return new DownloadTemplateUseCaseImpl(r, s);
    }
}
