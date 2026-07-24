package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.port.in.DownloadTemplateUseCase;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.query.DownloadTemplateQuery;
import com.reportplatform.core.template.application.view.TemplateContentView;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;

public final class DownloadTemplateUseCaseImpl implements DownloadTemplateUseCase {

    private final TemplateRepository repository;
    private final TemplateStoragePort storage;

    public DownloadTemplateUseCaseImpl(TemplateRepository r, TemplateStoragePort s) {
        this.repository = Objects.requireNonNull(r);
        this.storage = Objects.requireNonNull(s);
    }

    @Override
    public TemplateContentView execute(DownloadTemplateQuery q) {
        Objects.requireNonNull(q, "query");
        TemplateId id = TemplateId.of(q.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));
        byte[] content = storage.download(template.storageKey());
        return new TemplateContentView(
                template.id().value(),
                template.templateCode().value(),
                template.checksum().value(),
                content
        );
    }
}
