package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.UpdateTemplateMetadataCommand;
import com.reportplatform.core.template.application.port.in.UpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;

/** US-047 S1: cập nhật metadata + audit qua TemplateMetadataUpdatedEvent. */
public final class UpdateTemplateMetadataUseCaseImpl implements UpdateTemplateMetadataUseCase {
    private final TemplateRepository repository;
    private final TemplateEventPublisher publisher;

    public UpdateTemplateMetadataUseCaseImpl(TemplateRepository repository, TemplateEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository);
        this.publisher = Objects.requireNonNull(publisher);
    }

    @Override
    public TemplateView execute(UpdateTemplateMetadataCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId id = TemplateId.of(cmd.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));
        template.updateMetadata(cmd.name(), cmd.description(), cmd.outputFormats());
        ReportTemplate saved = repository.save(template);
        publisher.publishAll(saved.pullDomainEvents());
        return TemplateViewFactory.of(saved);
    }
}
