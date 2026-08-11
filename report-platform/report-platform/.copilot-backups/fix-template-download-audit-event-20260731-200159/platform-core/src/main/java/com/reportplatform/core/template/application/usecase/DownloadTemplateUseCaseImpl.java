package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.port.in.DownloadTemplateUseCase;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.query.DownloadTemplateQuery;
import com.reportplatform.core.template.application.view.TemplateContentView;
import com.reportplatform.core.template.domain.event.TemplateDownloadedEvent;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.exception.TemplateVersionNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersion;
import com.reportplatform.core.template.domain.model.TemplateVersionId;
import java.util.Objects;

public final class DownloadTemplateUseCaseImpl implements DownloadTemplateUseCase {
    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final TemplateEventPublisher publisher;
    private final TemplateEventPublisher eventPublisher;
    public DownloadTemplateUseCaseImpl(TemplateRepository repository,
            TemplateStoragePort storage, TemplateEventPublisher publisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
        this.repository = Objects.requireNonNull(repository);
        this.storage = Objects.requireNonNull(storage);
        this.publisher = Objects.requireNonNull(publisher);
    }
    @Override
    public TemplateContentView execute(DownloadTemplateQuery q) {
        Objects.requireNonNull(q, "query");
        TenantId tenantId = TenantId.of(q.tenantId());
        TemplateId templateId = TemplateId.of(q.templateId());
        TemplateVersionId versionId = TemplateVersionId.of(q.versionId());
        ReportTemplate template = repository.findByTenantAndId(tenantId, templateId)
                .orElseThrow(() -> new TemplateNotFoundException(templateId));
        TemplateVersion version = template.versions().stream()
                .filter(item -> item.id().equals(versionId))
                .findFirst()
                .orElseThrow(() -> new TemplateVersionNotFoundException(templateId, versionId));
        byte[] content = storage.download(version.storageKey());
        publisher.publish(TemplateDownloadedEvent.of(templateId, tenantId, versionId));
        return new TemplateContentView(template.id().value(), template.templateCode().value(),
                version.checksum().value(), content);
    }

    private static String safeString(java.util.function.Supplier<String> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
