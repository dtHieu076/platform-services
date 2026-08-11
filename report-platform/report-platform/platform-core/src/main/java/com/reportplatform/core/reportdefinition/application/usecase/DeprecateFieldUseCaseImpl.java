package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.DeprecateFieldCommand;
import com.reportplatform.core.reportdefinition.application.port.in.DeprecateFieldUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.Objects;

/** US-012 S3: deprecate field trên DRAFT version. Domain guard: chỉ DRAFT + field phải tồn tại. */
public final class DeprecateFieldUseCaseImpl implements DeprecateFieldUseCase {
    private final ReportDefinitionRepository repository;
    private final ReportDefinitionEventPublisher publisher;

    public DeprecateFieldUseCaseImpl(ReportDefinitionRepository repository,
                                     ReportDefinitionEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository);
        this.publisher = Objects.requireNonNull(publisher);
    }

    @Override
    public VersionView execute(DeprecateFieldCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        ReportDefinitionVersionId versionId = ReportDefinitionVersionId.of(cmd.versionId());
        def.deprecateField(versionId, cmd.fieldName());
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
        return ReportDefinitionViewFactory.versionView(
                saved.versions().stream()
                        .filter(v -> v.id().equals(versionId))
                        .findFirst().orElseThrow());
    }
}
