package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.command.ReplaceTemplateContentCommand;
import com.reportplatform.core.template.application.port.in.ReplaceTemplateContentUseCase;
import com.reportplatform.core.template.application.port.out.JrxmlParserPort;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateParameter;

import java.util.List;
import java.util.Objects;

public final class ReplaceTemplateContentUseCaseImpl implements ReplaceTemplateContentUseCase {

    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final JrxmlParserPort parser;
    private final TemplateEventPublisher publisher;

    public ReplaceTemplateContentUseCaseImpl(TemplateRepository r, TemplateStoragePort s,
                                             JrxmlParserPort p, TemplateEventPublisher pub) {
        this.repository = Objects.requireNonNull(r);
        this.storage = Objects.requireNonNull(s);
        this.parser = Objects.requireNonNull(p);
        this.publisher = Objects.requireNonNull(pub);
    }

    @Override
    public TemplateView execute(ReplaceTemplateContentCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TemplateId id = TemplateId.of(cmd.templateId());
        ReportTemplate template = repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));

        // Parse trước — fail sớm nếu invalid
        List<TemplateParameter> parameters = parser.parseParameters(cmd.jrxmlContent());

        // Overwrite storage tại key cũ
        storage.upload(template.storageKey(), cmd.jrxmlContent());

        JrxmlChecksum newChecksum = ChecksumCalculator.sha256Of(cmd.jrxmlContent());
        template.replaceContent(newChecksum, template.storageKey(), parameters);

        ReportTemplate saved = repository.save(template);
        publisher.publishAll(saved.pullDomainEvents());
        return TemplateViewFactory.of(saved);
    }
}
