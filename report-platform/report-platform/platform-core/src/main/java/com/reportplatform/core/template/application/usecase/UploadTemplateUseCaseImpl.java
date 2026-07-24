package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.command.UploadTemplateCommand;
import com.reportplatform.core.template.application.port.in.UploadTemplateUseCase;
import com.reportplatform.core.template.application.port.out.JrxmlParserPort;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.DuplicateTemplateCodeException;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateParameter;

import java.util.List;
import java.util.Objects;

public final class UploadTemplateUseCaseImpl implements UploadTemplateUseCase {

    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final JrxmlParserPort parser;
    private final TemplateEventPublisher publisher;

    public UploadTemplateUseCaseImpl(TemplateRepository r, TemplateStoragePort s,
                                     JrxmlParserPort p, TemplateEventPublisher pub) {
        this.repository = Objects.requireNonNull(r);
        this.storage = Objects.requireNonNull(s);
        this.parser = Objects.requireNonNull(p);
        this.publisher = Objects.requireNonNull(pub);
    }

    @Override
    public TemplateView execute(UploadTemplateCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());
        TemplateCode code = TemplateCode.of(cmd.templateCode());
        if (repository.existsByTenantAndCode(tenantId, code)) {
            throw new DuplicateTemplateCodeException(tenantId, code);
        }

        // 1. Parse trước — nếu invalid thì fail sớm, không upload lên S3.
        List<TemplateParameter> parameters = parser.parseParameters(cmd.jrxmlContent());

        // 2. Compute id + storage key trước khi tạo aggregate.
        TemplateId newId = TemplateId.newId();
        StorageObjectKey key = storage.computeKey(tenantId, newId);

        // 3. Upload content lên storage.
        storage.upload(key, cmd.jrxmlContent());

        // 4. Compute checksum + tạo aggregate.
        JrxmlChecksum checksum = ChecksumCalculator.sha256Of(cmd.jrxmlContent());
        ReportTemplate template = ReportTemplate.upload(
                newId, tenantId, code, cmd.name(), cmd.description(),
                cmd.outputFormats(), checksum, key, parameters);

        // 5. Save + publish events.
        ReportTemplate saved = repository.save(template);
        publisher.publishAll(saved.pullDomainEvents());
        return TemplateViewFactory.of(saved);
    }
}
