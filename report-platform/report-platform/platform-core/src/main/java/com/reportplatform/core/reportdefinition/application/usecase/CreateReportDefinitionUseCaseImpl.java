package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.application.command.CreateReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.CreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;
import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.domain.exception.DuplicateReportCodeException;
import com.reportplatform.core.reportdefinition.domain.exception.TenantNotActiveForDefinitionException;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;

import java.util.List;
import java.util.Objects;

public final class CreateReportDefinitionUseCaseImpl implements CreateReportDefinitionUseCase {
    private final ReportDefinitionRepository repository;
    private final TemplateSnapshotPort templatePort;
    private final TenantStatusLookupPort tenantStatusLookup;
    private final BindingPolicyPort bindingPolicy;
    private final ProviderLookupPort providerLookup;
    private final ReportDefinitionEventPublisher publisher;

    public CreateReportDefinitionUseCaseImpl(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                             TenantStatusLookupPort tenantStatusLookup,
                                             BindingPolicyPort bindingPolicy,
                                             ProviderLookupPort providerLookup,
                                             ReportDefinitionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.templatePort = Objects.requireNonNull(t);
        this.tenantStatusLookup = Objects.requireNonNull(tenantStatusLookup);
        this.bindingPolicy = Objects.requireNonNull(bindingPolicy);
        this.providerLookup = Objects.requireNonNull(providerLookup);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public ReportDefinitionView execute(CreateReportDefinitionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());
        if (!tenantStatusLookup.isActive(tenantId.value())) {
            throw new TenantNotActiveForDefinitionException(tenantId.value());   // US-010 S8
        }
        ReportCode code = ReportCode.of(cmd.reportCode());
        if (repository.existsByTenantAndCode(tenantId, code)) {
            throw new DuplicateReportCodeException(tenantId, code);              // US-010 S2
        }
        // [US-011 S3] provider hợp lệ + cùng tenant
        ProviderValidation.validate(providerLookup, cmd.providerId(), cmd.tenantId());

        TemplateSnapshotPort.TemplateSnapshot snapshot = templatePort.lookup(cmd.templateId())
                .orElseThrow(() -> new TemplateNotAvailableException(cmd.templateId()));

        // [US-011 S8] supportedFormats ⊆ khả năng template
        FormatPolicy.assertSubsetOfTemplate(cmd.supportedFormats(), snapshot.templateOutputFormats());

        List<ParameterBinding> bindings = BindingsMapper.toDomain(cmd.bindings());
        BindingsMapper.crossCheck(bindings, snapshot.jrxmlParameters(), bindingPolicy.strictBindingMode());

        ReportDefinition def = ReportDefinition.create(
                tenantId, code, cmd.name(), cmd.description(),
                cmd.templateId(), snapshot.checksum(),
                cmd.channelDefault(), cmd.templateComplexity(), bindings,
                cmd.providerId(), cmd.supportedFormats(), cmd.defaultFormat()   // S1 lưu + S6/S7 enforce ở domain
        );
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
        return ReportDefinitionViewFactory.definitionView(saved);
    }
}

/**
 * Local exception khi templateId không tồn tại (theo TemplateSnapshotPort).
 * Package-private, dùng chung trong application.usecase (Create/Add/Publish).
 */
class TemplateNotAvailableException extends RuntimeException implements NotFoundException {
    private final java.util.UUID templateId;
    public TemplateNotAvailableException(java.util.UUID templateId) {
        super("Template not available: " + templateId);
        this.templateId = templateId;
    }
    @Override public String errorCode() { return "TEMPLATE_NOT_AVAILABLE"; }
    @SuppressWarnings("unused") public java.util.UUID templateId() { return templateId; }
}
