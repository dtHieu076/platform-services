package com.reportplatform.core.template.application.port.out;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.StorageObjectKey;
import com.reportplatform.core.template.domain.model.TemplateId;

/**
 * Port lưu trữ file JRXML. Adapter impl bằng S3/MinIO.
 * Application service tính storageKey (theo tenant + templateId) trước khi gọi.
 */
public interface TemplateStoragePort {

    /**
     * Compute key theo convention: "tenants/{tenantId}/templates/{templateId}/report.jrxml".
     */
    StorageObjectKey computeKey(TenantId tenantId, TemplateId templateId);

    /** Upload content lên storage. Ghi đè nếu key đã tồn tại. */
    void upload(StorageObjectKey key, byte[] content);

    /** Download content từ storage. */
    byte[] download(StorageObjectKey key);

    /** Delete object khỏi storage. Idempotent — không throw nếu không tồn tại. */
    void delete(StorageObjectKey key);
}
