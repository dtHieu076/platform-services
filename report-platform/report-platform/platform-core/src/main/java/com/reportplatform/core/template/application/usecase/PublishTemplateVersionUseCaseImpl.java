package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.PublishTemplateVersionCommand;
import com.reportplatform.core.template.application.port.in.PublishTemplateVersionUseCase;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplatePublishPolicyPort;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.TemplateIntegrityException;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.exception.TemplateNotTestRenderedException;
import com.reportplatform.core.template.domain.exception.TemplateStorageException;
import com.reportplatform.core.template.domain.exception.TemplateVersionNotFoundException;
import com.reportplatform.core.template.domain.exception.TestRenderRequiredException;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersion;
import com.reportplatform.core.template.domain.model.TemplateVersionId;

import java.util.Objects;

/**
 * US-009. Trình tự: load -> [S2/S6] test-render gate -> [S7] integrity -> publish -> save+audit.
 *
 * <p>Test-render gate:
 *   version chưa test render:
 *     - policy bắt buộc -> TestRenderRequiredException (409, S6);
 *     - policy không bắt buộc + force=false -> TemplateNotTestRenderedException (409, S2 confirm);
 *     - force=true -> cho qua (đã cảnh báo phía client).
 */
public final class PublishTemplateVersionUseCaseImpl implements PublishTemplateVersionUseCase {
    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final TemplateEventPublisher publisher;
    private final TemplatePublishPolicyPort publishPolicy;

    public PublishTemplateVersionUseCaseImpl(TemplateRepository repository, TemplateStoragePort storage,
                                             TemplateEventPublisher publisher,
                                             TemplatePublishPolicyPort publishPolicy) {
        this.repository = Objects.requireNonNull(repository);
        this.storage = Objects.requireNonNull(storage);
        this.publisher = Objects.requireNonNull(publisher);
        this.publishPolicy = Objects.requireNonNull(publishPolicy);
    }

    @Override
    public TemplateView execute(PublishTemplateVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId templateId = TemplateId.of(cmd.templateId());
        TemplateVersionId versionId = TemplateVersionId.of(cmd.versionId());

        ReportTemplate template = repository.findById(templateId)
                .orElseThrow(() -> new TemplateNotFoundException(templateId));
        TemplateVersion target = template.findVersion(versionId)
                .orElseThrow(() -> new TemplateVersionNotFoundException(templateId, versionId));

        // [S2/S6] test-render gate
        if (!target.isTestRendered()) {
            if (publishPolicy.requireTestRenderBeforePublish()) {
                throw new TestRenderRequiredException(versionId);          // S6
            }
            if (!cmd.force()) {
                throw new TemplateNotTestRenderedException(versionId);      // S2 (confirm)
            }
            // force=true -> proceed (đã cảnh báo)
        }

        // [S7] integrity: tải file gốc + so lại checksum trước khi đổi trạng thái
        byte[] content;
        try {
            content = storage.download(target.storageKey());
        } catch (TemplateStorageException ex) {
            throw new TemplateIntegrityException("không tải được file gốc (" + target.storageKey() + ")");
        }
        JrxmlChecksum actual = ChecksumCalculator.sha256Of(content);
        if (!actual.equals(target.checksum())) {
            throw new TemplateIntegrityException("checksum không khớp (đã lưu=" + target.checksum()
                    + ", thực tế=" + actual + ")");
        }

        template.publishVersion(versionId, cmd.complexity(), cmd.subReportCount());
        ReportTemplate saved = repository.save(template);
        publisher.publishAll(saved.pullDomainEvents());
        return TemplateViewFactory.of(saved);
    }
}
