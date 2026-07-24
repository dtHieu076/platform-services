package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.UpdateDraftVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.UpdateDraftVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersion;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.List;
import java.util.Objects;

/**
 * Update DRAFT version. Nếu status != DRAFT → aggregate throw VersionNotMutableException.
 */
public final class UpdateDraftVersionUseCaseImpl implements UpdateDraftVersionUseCase {

    private final ReportDefinitionRepository repository;
    private final TemplateSnapshotPort templatePort;

    public UpdateDraftVersionUseCaseImpl(ReportDefinitionRepository r, TemplateSnapshotPort t) {
        this.repository = Objects.requireNonNull(r);
        this.templatePort = Objects.requireNonNull(t);
    }

    @Override
    public VersionView execute(UpdateDraftVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        ReportDefinitionVersionId versionId = ReportDefinitionVersionId.of(cmd.versionId());

        // Load JRXML params từ templateId của version hiện tại (không đổi templateId qua update).
        ReportDefinitionVersion target = def.versions().stream()
                .filter(v -> v.id().equals(versionId))
                .findFirst()
                .orElseThrow(() -> new VersionNotFoundException(id, versionId));

        List<ParameterBinding> bindings = BindingsMapper.toDomain(cmd.bindings());

        templatePort.lookup(target.templateId()).ifPresent(snapshot ->
                BindingsMapper.validateAgainstJrxml(bindings, snapshot.jrxmlParameterNames()));

        def.updateDraftBindings(versionId, bindings);
        def.updateDraftChannelDefault(versionId, cmd.channelDefault());
        def.updateDraftComplexity(versionId, cmd.templateComplexity());

        ReportDefinition saved = repository.save(def);
        return ReportDefinitionViewFactory.versionView(
                saved.versions().stream()
                        .filter(v -> v.id().equals(versionId))
                        .findFirst().orElseThrow()
        );
    }
}
