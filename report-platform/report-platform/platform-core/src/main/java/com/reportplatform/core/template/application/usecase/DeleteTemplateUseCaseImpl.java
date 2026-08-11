package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.DeleteTemplateCommand;
import com.reportplatform.core.template.application.port.in.DeleteTemplateUseCase;
import com.reportplatform.core.template.application.port.out.TemplateDependencyContributor;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.domain.event.TemplateDeletedEvent;
import com.reportplatform.core.template.domain.exception.TemplateInUseException;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersion;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * US-047 xoá cứng có kiểm soát:
 *   - Gom số tham chiếu từ mọi TemplateDependencyContributor (Definition + job).
 *   - [S3/S5] còn tham chiếu -> TemplateInUseException (409), gợi ý INACTIVE/ARCHIVED.
 *   - [S4] sạch -> xoá DB + dọn storage mọi version + audit TemplateDeletedEvent.
 */
public final class DeleteTemplateUseCaseImpl implements DeleteTemplateUseCase {
    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final TemplateEventPublisher publisher;
    private final List<TemplateDependencyContributor> dependencyContributors;

    public DeleteTemplateUseCaseImpl(TemplateRepository repository, TemplateStoragePort storage,
                                     TemplateEventPublisher publisher,
                                     List<TemplateDependencyContributor> dependencyContributors) {
        this.repository = Objects.requireNonNull(repository);
        this.storage = Objects.requireNonNull(storage);
        this.publisher = Objects.requireNonNull(publisher);
        this.dependencyContributors = Objects.requireNonNull(dependencyContributors);
    }

    @Override
    public void execute(DeleteTemplateCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId id = TemplateId.of(cmd.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));

        // [S3/S5] gom phụ thuộc còn tồn tại.
        List<String> blocking = new ArrayList<>();
        for (TemplateDependencyContributor c : dependencyContributors) {
            long n = c.countReferences(id.value());
            if (n > 0) blocking.add(c.dependencyType() + "=" + n);
        }
        if (!blocking.isEmpty()) {
            throw new TemplateInUseException(id, String.join(", ", blocking));
        }

        // [S4] sạch -> xoá cứng (DB trước; storage dọn best-effort sau).
        repository.delete(id);
        for (TemplateVersion v : template.versions()) {
            try {
                storage.delete(v.storageKey());
            } catch (RuntimeException ex) {
                // log-only: DB đã commit, orphan file để cleanup scheduler dọn (nếu có).
            }
        }
        publisher.publish(TemplateDeletedEvent.of(id, template.tenantId(),
                template.versionForDownload().storageKey()));
    }
}
