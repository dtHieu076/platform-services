package com.reportplatform.core.reportdefinition.application.view;

import java.time.Instant;
import java.util.UUID;

/**
 * US-044 S2 (PA C). Trả CẢ HAI số:
 *   fieldUsedJobs     = job field THỰC SỰ được feed data (resolved=true).
 *   fieldDeclaredJobs = tổng record field được ghi lúc render (khai).
 * fieldUsageTraceable=true nếu nguồn field-usage khả dụng; false -> verdict UNAVAILABLE.
 */
public record FieldImpactView(
        UUID definitionId, UUID versionId, String fieldName,
        boolean fieldExists, Integer deprecatedSinceVersion,
        boolean fieldUsageTraceable,
        Long fieldUsedJobs, Long fieldDeclaredJobs, Instant fieldLastUsedAt,
        ImpactVerdict verdict, String message
) {}
