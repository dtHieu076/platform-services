package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.PublishVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.PublishVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionEventPublisher;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.exception.TemplateVersionNotActiveException;
import com.reportplatform.core.reportdefinition.domain.exception.UnconfirmedExtraFieldException;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersion;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.List;
import java.util.Objects;

/**
 * US-042: cross-check ĐỒNG BỘ LÚC PUBLISH. US-010 S7: chặn nếu template chưa ACTIVE.
 * US-042 S3 (soft): còn field thừa và chưa confirm -> 409. (Giữ nguyên logic Lượt 8.)
 */
public final class PublishVersionUseCaseImpl implements PublishVersionUseCase {
    private final ReportDefinitionRepository repository;
    private final TemplateSnapshotPort templatePort;
    private final BindingPolicyPort bindingPolicy;
    private final ReportDefinitionEventPublisher publisher;

    public PublishVersionUseCaseImpl(ReportDefinitionRepository r, TemplateSnapshotPort t,
                                     BindingPolicyPort bindingPolicy,
                                     ReportDefinitionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.templatePort = Objects.requireNonNull(t);
        this.bindingPolicy = Objects.requireNonNull(bindingPolicy);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public VersionView execute(PublishVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ReportDefinitionId id = ReportDefinitionId.of(cmd.definitionId());
        ReportDefinition def = repository.findById(id)
                .orElseThrow(() -> new ReportDefinitionNotFoundException(id));
        ReportDefinitionVersionId versionId = ReportDefinitionVersionId.of(cmd.versionId());
        ReportDefinitionVersion target = def.versions().stream()
                .filter(v -> v.id().equals(versionId))
                .findFirst()
                .orElseThrow(() -> new VersionNotFoundException(id, versionId));

        TemplateSnapshotPort.TemplateSnapshot snapshot = templatePort.lookup(target.templateId())
                .orElseThrow(() -> new TemplateNotAvailableException(target.templateId()));

        // [US-010 S7] template phải có version ACTIVE (PUBLISHED).
        if (!snapshot.isTemplateVersionActive()) {
            throw new TemplateVersionNotActiveException(
                    target.templateId(), snapshot.templateVersionStatus());
        }
        // [US-011 S8] tái kiểm formats ⊆ khả năng template (phòng template đổi khả năng).
        FormatPolicy.assertSubsetOfTemplate(target.supportedFormats(), snapshot.templateOutputFormats());

        // [US-042 S1/S2/S4/S5] cross-check authoritative; field thừa -> cảnh báo (soft) hoặc chặn (strict).
        List<String> extraWarnings = BindingsMapper.crossCheck(
                target.parameterBindings(), snapshot.jrxmlParameters(), bindingPolicy.strictBindingMode());
        // [US-042 S3 soft] còn field thừa mà chưa xác nhận -> chặn.
        if (!extraWarnings.isEmpty() && !cmd.confirmExtraFields()) {
            throw new UnconfirmedExtraFieldException(extraWarnings);
        }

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
