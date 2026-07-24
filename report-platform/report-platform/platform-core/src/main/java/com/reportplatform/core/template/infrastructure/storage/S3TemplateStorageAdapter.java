package com.reportplatform.core.template.infrastructure.storage;

import com.reportplatform.core.platform.storage.S3StorageClient;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.port.out.TemplateStoragePort;
import com.reportplatform.core.template.domain.exception.TemplateStorageException;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;

/**
 * Adapter dùng {@link S3StorageClient} ở tầng platform.
 *
 * <p>{@link S3StorageClient} bắt buộc expose:
 * <pre>
 *   void putObject(String key, byte[] content);
 *   byte[] getObject(String key);
 *   void deleteObject(String key);   // idempotent
 * </pre>
 *
 * <p>Bucket được config ở tầng platform (default bucket hoặc theo tenant).
 * Adapter này chỉ truyền {@code key}; nếu cần multi-bucket theo tenant, thêm
 * logic tại đây (VD nhìn vào TenantConfig).
 */
public final class S3TemplateStorageAdapter implements TemplateStoragePort {

    private static final String KEY_TEMPLATE = "tenants/%s/templates/%s/report.jrxml";

    private final S3StorageClient client;

    public S3TemplateStorageAdapter(S3StorageClient client) {
        this.client = Objects.requireNonNull(client);
    }

    @Override
    public StorageObjectKey computeKey(TenantId tenantId, TemplateId templateId) {
        return StorageObjectKey.of(String.format(KEY_TEMPLATE, tenantId.value(), templateId.value()));
    }

    @Override
    public void upload(StorageObjectKey key, byte[] content) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(content, "content");
        try {
            client.putObject(key.value(), content);
        } catch (RuntimeException ex) {
            throw new TemplateStorageException("Failed to upload template to storage: " + key, ex);
        }
    }

    @Override
    public byte[] download(StorageObjectKey key) {
        Objects.requireNonNull(key, "key");
        try {
            return client.getObject(key.value());
        } catch (RuntimeException ex) {
            throw new TemplateStorageException("Failed to download template from storage: " + key, ex);
        }
    }

    @Override
    public void delete(StorageObjectKey key) {
        Objects.requireNonNull(key, "key");
        try {
            client.deleteObject(key.value());
        } catch (RuntimeException ex) {
            throw new TemplateStorageException("Failed to delete template from storage: " + key, ex);
        }
    }
}
