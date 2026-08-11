package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.UpdateDraftVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.UpdateDraftVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;
import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;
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

/** Update DRAFT version. status != DRAFT -> aggregate ném VersionNotMutableException. */
public final class UpdateDraftVersionUseCaseImpl implements UpdateDraftVersionUseCase {
    private final ReportDefinitionRepository repository;
    private final TemplateSnapshotPort templatePort;
    private final BindingPolicyPort bindingPolicy;
    private final ProviderLookupPort providerLookup;

    public UpdateDraftVersionUseCaseImpl(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                         BindingPolicyPort bindingPolicy,
                                         ProviderLookupPort providerLookup) {
        this.repository = Objects.requireNonNull(r);
        this.templatePort = Objects.requireNonNull(t);
        this.bindingPolicy = Objects.requireNonNull(bindingPolicy);
        this.providerLookup = Objects.requireNonNull(providerLookup);
    }

    @Override
    public VersionView execute(UpdateDraftVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        ReportDefinitionVersionId versionId = ReportDefinitionVersionId.of(cmd.versionId());
        ReportDefinitionVersion target = def.versions().stream()
                .filter(v -> v.id().equals(versionId))
                .findFirst()
                .orElseThrow(() -> new VersionNotFoundException(id, versionId));

        // [US-011 S3] provider hợp lệ + cùng tenant
        ProviderValidation.validate(providerLookup, cmd.providerId(), def.tenantId().value());

        List<ParameterBinding> bindings = BindingsMapper.toDomain(cmd.bindings());
        final boolean strict = bindingPolicy.strictBindingMode();
        templatePort.lookup(target.templateId()).ifPresent(snapshot -> {
            // [US-011 S8]
            FormatPolicy.assertSubsetOfTemplate(cmd.supportedFormats(), snapshot.templateOutputFormats());
            // [US-042] cross-check bindings
            BindingsMapper.crossCheck(bindings, snapshot.jrxmlParameters(), strict);
        });

        def.updateDraftBindings(versionId, bindings);
        def.updateDraftChannelDefault(versionId, cmd.channelDefault());
        def.updateDraftComplexity(versionId, cmd.templateComplexity());
        def.updateDraftProvider(versionId, cmd.providerId());
        def.updateDraftFormats(versionId, cmd.supportedFormats(), cmd.defaultFormat());   // S6/S7 enforce ở domain
        ReportDefinition saved = repository.save(def);
        return ReportDefinitionViewFactory.versionView(
                saved.versions().stream()
                        .filter(v -> v.id().equals(versionId))
                        .findFirst().orElseThrow()
        );
    }
}
