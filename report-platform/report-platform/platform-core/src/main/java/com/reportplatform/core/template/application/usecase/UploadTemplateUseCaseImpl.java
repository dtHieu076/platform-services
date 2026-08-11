package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.command.UploadTemplateCommand;
import com.reportplatform.core.template.application.port.in.UploadTemplateUseCase;
import com.reportplatform.core.template.application.port.out.JrxmlParserPort;
import com.reportplatform.core.template.application.port.out.JrxmlSecurityScannerPort;
import com.reportplatform.core.template.application.port.out.TemplateEventPublisher;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.DuplicateTemplateContentException;
import com.reportplatform.core.template.domain.exception.JrxmlTooLargeException;
import com.reportplatform.core.template.domain.model.JrxmlChecksum;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateParameter;
import com.reportplatform.core.template.domain.model.TemplateVersion;
import com.reportplatform.core.template.domain.model.TemplateVersionNumber;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * US-007. Trình tự: kiểm size (S5) -> quét an toàn (S6) -> parse (S3) -> checksum ->
 * tạo template+v1 hoặc thêm version (S4) -> chặn trùng checksum (S8) -> lưu + publish event (S1).
 * Storage key theo TỪNG version (không ghi đè): tenants/{tenant}/templates/{tpl}/v{n}/report.jrxml.
 */
public final class UploadTemplateUseCaseImpl implements UploadTemplateUseCase {
    private final TemplateRepository repository;
    private final TemplateStoragePort storage;
    private final JrxmlParserPort parser;
    private final JrxmlSecurityScannerPort securityScanner;
    private final TemplateEventPublisher publisher;
    private final long maxJrxmlBytes;

    public UploadTemplateUseCaseImpl(TemplateRepository repository, TemplateStoragePort storage,
                                     JrxmlParserPort parser, JrxmlSecurityScannerPort securityScanner,
                                     TemplateEventPublisher publisher, long maxJrxmlBytes) {
        this.repository = Objects.requireNonNull(repository);
        this.storage = Objects.requireNonNull(storage);
        this.parser = Objects.requireNonNull(parser);
        this.securityScanner = Objects.requireNonNull(securityScanner);
        this.publisher = Objects.requireNonNull(publisher);
        if (maxJrxmlBytes <= 0) throw new IllegalArgumentException("maxJrxmlBytes must be > 0");
        this.maxJrxmlBytes = maxJrxmlBytes;
    }

    @Override
    public TemplateView execute(UploadTemplateCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        byte[] content = cmd.jrxmlContent();

        // [S5] giới hạn kích thước
        if (content.length > maxJrxmlBytes) {
            throw new JrxmlTooLargeException(content.length, maxJrxmlBytes);
        }
        // [S6] quét an toàn (tắt DTD/entity, chặn scriptlet) — trước khi parse Jasper
        securityScanner.scan(content);
        // [S3] parse cú pháp + trích parameters (parser ném InvalidJrxmlException nếu hỏng)
        List<TemplateParameter> parameters = parser.parseParameters(content);

        JrxmlChecksum checksum = ChecksumCalculator.sha256Of(content);

        TenantId tenantId = TenantId.of(cmd.tenantId());
        TemplateCode code = TemplateCode.of(cmd.templateCode());
        Optional<ReportTemplate> existing = repository.findByTenantAndCode(tenantId, code);

        ReportTemplate toSave;
        if (existing.isEmpty()) {
            // [S1] template mới + version 1 DRAFT
            TemplateId newId = TemplateId.newId();
            StorageObjectKey key = versionKey(tenantId, newId, 1);
            storage.upload(key, content);
            TemplateVersion v1 = TemplateVersion.createDraft(
                    TemplateVersionNumber.first(), checksum, key, parameters);
            toSave = ReportTemplate.create(newId, tenantId, code,
                    cmd.name(), cmd.description(), cmd.outputFormats(), v1);
        } else {
            // [S4] template đã có -> thêm version mới; [S8] cảnh báo nếu trùng checksum
            ReportTemplate template = existing.get();
            if (template.hasVersionWithChecksum(checksum) && !cmd.forceOnDuplicateContent()) {
                throw new DuplicateTemplateContentException(checksum.value());
            }
            int nextNo = template.nextVersionNumber().value();
            StorageObjectKey key = versionKey(tenantId, template.id(), nextNo);
            storage.upload(key, content);
            TemplateVersion v = TemplateVersion.createDraft(
                    TemplateVersionNumber.of(nextNo), checksum, key, parameters);
            template.addDraftVersion(v);
            toSave = template;
        }

        ReportTemplate saved = repository.save(toSave);
        publisher.publishAll(saved.pullDomainEvents());   // audit TEMPLATE_UPLOADED (S1)
        return TemplateViewFactory.of(saved);
    }

    private static StorageObjectKey versionKey(TenantId tenantId, TemplateId templateId, int versionNo) {
        return StorageObjectKey.of("tenants/" + tenantId.value()
                + "/templates/" + templateId.value()
                + "/v" + versionNo + "/report.jrxml");
    }
}
