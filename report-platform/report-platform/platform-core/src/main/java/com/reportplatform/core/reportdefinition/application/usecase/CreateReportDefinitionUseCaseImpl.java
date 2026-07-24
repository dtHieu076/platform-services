package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.CreateReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.CreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.domain.exception.DuplicateReportCodeException;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.List;
import java.util.Objects;

public final class CreateReportDefinitionUseCaseImpl implements CreateReportDefinitionUseCase {

    private final ReportDefinitionRepository repository;
    private final TemplateSnapshotPort templatePort;
    private final ReportDefinitionEventPublisher publisher;

    public CreateReportDefinitionUseCaseImpl(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                             ReportDefinitionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.templatePort = Objects.requireNonNull(t);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public ReportDefinitionView execute(CreateReportDefinitionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());
        ReportCode code = ReportCode.of(cmd.reportCode());
        if (repository.existsByTenantAndCode(tenantId, code)) {
            throw new DuplicateReportCodeException(tenantId, code);
        }

        TemplateSnapshotPort.TemplateSnapshot snapshot = templatePort.lookup(cmd.templateId())
                .orElseThrow(() -> new TemplateNotAvailableException(cmd.templateId()));

        List<ParameterBinding> bindings = BindingsMapper.toDomain(cmd.bindings());
        BindingsMapper.validateAgainstJrxml(bindings, snapshot.jrxmlParameterNames());

        ReportDefinition def = ReportDefinition.create(
                tenantId, code, cmd.name(), cmd.description(),
                cmd.templateId(), snapshot.checksum(),
                cmd.channelDefault(), cmd.templateComplexity(), bindings
        );
        ReportDefinition saved = repository.save(def);
        publisher.publishAll(saved.pullDomainEvents());
        return ReportDefinitionViewFactory.definitionView(saved);
    }
}

/**
 * Local exception khi templateId truyền vào không tồn tại (theo TemplateSnapshotPort).
 * Không đặt vào domain vì đây là cross-context lookup — coi như "input reference invalid".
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
