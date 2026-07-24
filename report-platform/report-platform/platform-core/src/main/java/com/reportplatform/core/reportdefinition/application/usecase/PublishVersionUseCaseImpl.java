package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.PublishVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.PublishVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.Objects;

public final class PublishVersionUseCaseImpl implements PublishVersionUseCase {

    private final ReportDefinitionRepository repository;
    private final ReportDefinitionEventPublisher publisher;

    public PublishVersionUseCaseImpl(ReportDefinitionRepository r, ReportDefinitionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public VersionView execute(PublishVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        ReportDefinitionVersionId versionId = ReportDefinitionVersionId.of(cmd.versionId());
        def.publishVersion(versionId);
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
        return ReportDefinitionViewFactory.versionView(
                saved.versions().stream()
                        .filter(v -> v.id().equals(versionId))
                        .findFirst().orElseThrow()
        );
    }
}
