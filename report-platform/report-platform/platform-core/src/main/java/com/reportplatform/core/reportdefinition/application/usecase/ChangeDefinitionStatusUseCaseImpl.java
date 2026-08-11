package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.ChangeDefinitionStatusCommand;
import com.reportplatform.core.reportdefinition.application.port.in.ChangeDefinitionStatusUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;

import java.util.Objects;

/** US-011 S5: đổi DefinitionStatus. Idempotent ở domain; emit event audit khi đổi thật. */
public final class ChangeDefinitionStatusUseCaseImpl implements ChangeDefinitionStatusUseCase {
    private final ReportDefinitionRepository repository;
    private final ReportDefinitionEventPublisher publisher;

    public ChangeDefinitionStatusUseCaseImpl(ReportDefinitionRepository repository,
                                             ReportDefinitionEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository);
        this.publisher = Objects.requireNonNull(publisher);
    }

    @Override
    public ReportDefinitionView execute(ChangeDefinitionStatusCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        def.changeStatus(cmd.newStatus());
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
        return ReportDefinitionViewFactory.definitionView(saved);
    }
}
