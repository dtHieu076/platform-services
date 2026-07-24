package com.reportplatform.core.job.application.command;

import com.reportplatform.core.job.domain.model.OutputFormat;

import java.util.UUID;

/**
 * Consumer submit yêu cầu render report.
 * tenantId + consumerId thường lấy từ SecurityContext (ApiKeyAuthFilter).
 * channelOverride nullable — nếu null thì dùng ChannelDefault của definition version.
 */
public record SubmitReportCommand(
        UUID tenantId,
        UUID consumerId,
        UUID definitionId,
        String correlationId,
        OutputFormat outputFormat,
        String channelOverride    // nullable: "SYNC"/"ASYNC"/null
) {}
