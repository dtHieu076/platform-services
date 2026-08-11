package com.reportplatform.core.reportdefinition.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Port US-044 — usage từ feature job/generation. Optional.empty() = NGUỒN KHÔNG KHẢ DỤNG (S5).
 */
public interface DefinitionUsagePort {
    /** #1: usage 1 definition version (kèm pinnedConsumers chính xác). empty = S5. */
    Optional<VersionUsage> versionUsage(UUID versionId);
    /** #3: usage job theo 1 template version (qua checksum). empty = S5. */
    Optional<TemplateVersionJobUsage> templateVersionJobUsage(String templateChecksum);
    /** #2 (PA C): field usage theo 1 field của 1 version. empty = nguồn field-usage lỗi. */
    Optional<FieldUsage> fieldUsage(UUID versionId, String fieldName);
    /** Số Definition tham chiếu templateId — dữ liệu nội bộ reportdefinition, luôn khả dụng. */
    long definitionsReferencingTemplate(UUID templateId);

    record VersionUsage(long totalJobs, long distinctConsumers, long pinnedConsumers,
                        long runningJobs, Instant lastSubmittedAt) {}
    record TemplateVersionJobUsage(long totalJobs, long runningJobs, Instant lastSubmittedAt) {}
    record FieldUsage(long usedJobs, long declaredJobs, Instant lastUsedAt) {}
}
