package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.AddVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AddVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;
import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersion;

import java.util.List;
import java.util.Objects;

public final class AddVersionUseCaseImpl implements AddVersionUseCase {
    private final ReportDefinitionRepository repository;
    private final TemplateSnapshotPort templatePort;
    private final BindingPolicyPort bindingPolicy;
    private final ProviderLookupPort providerLookup;
    private final ReportDefinitionEventPublisher publisher;

    public AddVersionUseCaseImpl(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                 BindingPolicyPort bindingPolicy,
                                 ProviderLookupPort providerLookup,
                                 ReportDefinitionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.templatePort = Objects.requireNonNull(t);
        this.bindingPolicy = Objects.requireNonNull(bindingPolicy);
        this.providerLookup = Objects.requireNonNull(providerLookup);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public VersionView execute(AddVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));

        // [US-011 S3] provider hợp lệ + cùng tenant của definition
        ProviderValidation.validate(providerLookup, cmd.providerId(), def.tenantId().value());

        TemplateSnapshotPort.TemplateSnapshot snapshot = templatePort.lookup(cmd.templateId())
                .orElseThrow(() -> new TemplateNotAvailableException(cmd.templateId()));

        // [US-011 S8]
        FormatPolicy.assertSubsetOfTemplate(cmd.supportedFormats(), snapshot.templateOutputFormats());

        List<ParameterBinding> bindings = BindingsMapper.toDomain(cmd.bindings());
        BindingsMapper.crossCheck(bindings, snapshot.jrxmlParameters(), bindingPolicy.strictBindingMode());

        ReportDefinitionVersion newVersion = def.addVersion(
                cmd.templateId(), snapshot.checksum(),
                cmd.channelDefault(), cmd.templateComplexity(), bindings,
                cmd.providerId(), cmd.supportedFormats(), cmd.defaultFormat()
        );
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
        return ReportDefinitionViewFactory.versionView(
                saved.versions().stream()
                        .filter(v -> v.id().equals(newVersion.id()))
                        .findFirst().orElseThrow()
        );
    }
}
