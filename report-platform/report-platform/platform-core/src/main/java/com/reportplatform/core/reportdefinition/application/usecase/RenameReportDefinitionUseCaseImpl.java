package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.RenameReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.RenameReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;

import java.util.Objects;

public final class RenameReportDefinitionUseCaseImpl implements RenameReportDefinitionUseCase {

    private final ReportDefinitionRepository repository;

    public RenameReportDefinitionUseCaseImpl(ReportDefinitionRepository r) {
        this.repository = Objects.requireNonNull(r);
    }

    @Override
    public ReportDefinitionView execute(RenameReportDefinitionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        def.rename(cmd.name(), cmd.description());
        return ReportDefinitionViewFactory.definitionView(repository.save(def));
    }
}
