package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

/**
 * SNAPSHOT nội bộ của job — capture thông tin definition version tại thời điểm submit.
 *
 * <p>§8.4 — Job KHÔNG import {@code reportdefinition.domain.model.ReportDefinitionVersion}.
 * Thay vào đó định nghĩa snapshot riêng với đúng field job cần dùng để render.
 * Application service resolve snapshot qua port {@code ReportDefinitionLookupPort} (lượt 9).
 *
 * @param definitionId    id definition
 * @param versionId       id version cụ thể (đã PUBLISHED)
 * @param versionNumber   số version
 * @param templateId      id template để render
 * @param templateChecksum checksum verify integrity khi render
 */
public record ReportDefinitionVersionSnapshot(
        UUID definitionId,
        UUID versionId,
        int versionNumber,
        UUID templateId,
        String templateChecksum
) implements ValueObject {
    public ReportDefinitionVersionSnapshot {
        Objects.requireNonNull(definitionId, "definitionId");
        Objects.requireNonNull(versionId, "versionId");
        Objects.requireNonNull(templateId, "templateId");
        Objects.requireNonNull(templateChecksum, "templateChecksum");
        if (versionNumber < 1) throw new IllegalArgumentException("versionNumber >= 1");
    }
}
