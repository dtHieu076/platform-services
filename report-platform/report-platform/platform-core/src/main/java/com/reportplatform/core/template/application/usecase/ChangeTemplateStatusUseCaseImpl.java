package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.ChangeTemplateStatusCommand;
import com.reportplatform.core.template.application.port.in.ChangeTemplateStatusUseCase;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;

/**
 * US-047: đổi status template. Domain enforce transition hợp lệ (InvalidTemplateStatusTransition).
 * Emit TemplateStatusChangedEvent -> audit.
 */
public final class ChangeTemplateStatusUseCaseImpl implements ChangeTemplateStatusUseCase {
    private final TemplateRepository repository;
    private final TemplateEventPublisher publisher;

    public ChangeTemplateStatusUseCaseImpl(TemplateRepository repository, TemplateEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository);
        this.publisher = Objects.requireNonNull(publisher);
    }

    @Override
    public TemplateView execute(ChangeTemplateStatusCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId id = TemplateId.of(cmd.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));
        template.changeStatus(cmd.newStatus());
        ReportTemplate saved = repository.save(template);
        publisher.publishAll(saved.pullDomainEvents());
        return TemplateViewFactory.of(saved);
    }
}
