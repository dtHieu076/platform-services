package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.UpdateTemplateMetadataCommand;
import com.reportplatform.core.template.application.port.in.UpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;

public final class UpdateTemplateMetadataUseCaseImpl implements UpdateTemplateMetadataUseCase {

    private final TemplateRepository repository;

    public UpdateTemplateMetadataUseCaseImpl(TemplateRepository r) {
        this.repository = Objects.requireNonNull(r);
    }

    @Override
    public TemplateView execute(UpdateTemplateMetadataCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId id = TemplateId.of(cmd.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));
        template.updateMetadata(cmd.name(), cmd.description(), cmd.outputFormats());
        return TemplateViewFactory.of(repository.save(template));
    }
}
