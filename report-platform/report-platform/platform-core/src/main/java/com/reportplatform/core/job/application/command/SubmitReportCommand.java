package com.reportplatform.core.job.application.command;

import com.reportplatform.core.job.domain.model.OutputFormat;
import java.util.UUID;

/**
 * Consumer submit yêu cầu render report.
 * tenantId + consumerId thường lấy từ SecurityContext (ApiKeyAuthFilter).
 * channelOverride nullable — null thì dùng ChannelDefault của definition version.
 * version nullable (US-012 S2): null = PUBLISHED mới nhất; có = pin đúng version đó
 *   (chỉ PUBLISHED/ARCHIVED — A1). Pin sai -> VersionNotPinnableException (B1).
 */
public record SubmitReportCommand(
        UUID tenantId,
        UUID consumerId,
        UUID definitionId,
        String correlationId,
        OutputFormat outputFormat,
        String channelOverride,   // nullable: "SYNC"/"ASYNC"/null
        Integer version           // nullable: pin versionNumber; null = PUBLISHED mới nhất
) {}
