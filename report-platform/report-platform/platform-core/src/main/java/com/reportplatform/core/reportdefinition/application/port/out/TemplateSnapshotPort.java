package com.reportplatform.core.reportdefinition.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * Cross-feature port — feature {@code reportdefinition} cần đọc checksum của 1 template
 * (thuộc feature {@code template}) tại thời điểm tạo/add version, để lưu snapshot.
 *
 * <p>§8.1 — port do reportdefinition tự khai báo. Adapter thuộc reportdefinition/infrastructure,
 * bên trong nó mới gọi tới TemplateReadModel của feature template.
 * → domain/application của reportdefinition KHÔNG import bất kỳ class nào của template.
 *
 * @param templateId  UUID của template
 * @param snapshot    checksum + trạng thái tồn tại
 */
public interface TemplateSnapshotPort {

    Optional<TemplateSnapshot> lookup(UUID templateId);

    /**
     * @param templateId       id template
     * @param checksum         SHA-256 hex của JRXML content hiện tại
     * @param jrxmlParameterNames tên các parameter đang có trong JRXML (dùng validate bindings)
     */
    record TemplateSnapshot(UUID templateId, String checksum, java.util.List<String> jrxmlParameterNames) {}
}
