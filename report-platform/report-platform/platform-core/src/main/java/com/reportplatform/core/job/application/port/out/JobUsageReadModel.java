package com.reportplatform.core.job.application.port.out;

import java.time.Instant;
import java.util.UUID;

/**
 * READ side công khai của feature job: thống kê usage từ report_job / report_job_field_usage
 * (job SỞ HỮU 2 bảng này). reportdefinition/US-044 gọi qua port này — KHÔNG chọc thẳng bảng job.
 */
public interface JobUsageReadModel {
    /** Usage theo 1 version của Report Definition. #1: pinnedConsumers đọc explicit_version_pin. */
    VersionUsage usageByDefinitionVersion(UUID versionId);
    /** #3: usage job theo template_checksum (1 template version cụ thể). */
    TemplateVersionUsage usageByTemplateChecksum(String templateChecksum);
    /** #2 (PA C): usage theo 1 field của 1 version. usedJobs=resolved true; declaredJobs=tổng record. */
    FieldUsage fieldUsage(UUID versionId, String fieldName);

    /** lastSubmittedAt nullable. runningJobs = job non-terminal. */
    record VersionUsage(long totalJobs, long distinctConsumers, long pinnedConsumers,
                        long runningJobs, Instant lastSubmittedAt) {}
    record TemplateVersionUsage(long totalJobs, long runningJobs, Instant lastSubmittedAt) {}
    /** usedJobs = số job field được FEED DATA (resolved=true); declaredJobs = tổng record ghi. */
    record FieldUsage(long usedJobs, long declaredJobs, Instant lastUsedAt) {}
}
