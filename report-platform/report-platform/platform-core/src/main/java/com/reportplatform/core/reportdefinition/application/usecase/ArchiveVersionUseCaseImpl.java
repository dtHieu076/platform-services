package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.ArchiveVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.ArchiveVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.Objects;

public final class ArchiveVersionUseCaseImpl implements ArchiveVersionUseCase {

    private final ReportDefinitionRepository repository;

    public ArchiveVersionUseCaseImpl(ReportDefinitionRepository r) {
        this.repository = Objects.requireNonNull(r);
    }

    @Override
    public VersionView execute(ArchiveVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        ReportDefinitionVersionId versionId = ReportDefinitionVersionId.of(cmd.versionId());
        def.archiveVersion(versionId);
        ReportDefinition saved = repository.save(def);
        return ReportDefinitionViewFactory.versionView(
                saved.versions().stream()
                        .filter(v -> v.id().equals(versionId))
                        .findFirst().orElseThrow()
        );
    }
}
