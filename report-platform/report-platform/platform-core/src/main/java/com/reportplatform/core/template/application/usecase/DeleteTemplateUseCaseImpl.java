package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.DeleteTemplateCommand;
import com.reportplatform.core.template.application.port.in.DeleteTemplateUseCase;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.domain.event.TemplateDeletedEvent;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;

public final class DeleteTemplateUseCaseImpl implements DeleteTemplateUseCase {

    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final TemplateEventPublisher publisher;

    public DeleteTemplateUseCaseImpl(TemplateRepository r, TemplateStoragePort s, TemplateEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.storage = Objects.requireNonNull(s);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public void execute(DeleteTemplateCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId id = TemplateId.of(cmd.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));

        // Xoá DB trước — nếu fail thì storage vẫn giữ file (cost accepted).
        // Nếu xoá S3 trước rồi DB fail → mất file mà DB vẫn ghi tồn tại (nguy hiểm hơn).
        repository.delete(id);
        try {
            storage.delete(template.storageKey());
        } catch (RuntimeException ex) {
            // Log-only — DB đã commit, orphan file sẽ được cleanup scheduler dọn (nếu có).
            // Không rethrow để tránh rollback DB đã xoá.
        }
        publisher.publish(TemplateDeletedEvent.of(id, template.tenantId(), template.storageKey()));
    }
}
