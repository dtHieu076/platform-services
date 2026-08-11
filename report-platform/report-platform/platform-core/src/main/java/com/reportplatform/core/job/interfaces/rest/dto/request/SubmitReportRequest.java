package com.reportplatform.core.job.interfaces.rest.dto.request;

import com.reportplatform.core.job.domain.model.OutputFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Consumer submit report. version nullable (US-012 S2): pin versionNumber cụ thể;
 * bỏ trống = dùng PUBLISHED mới nhất.
 */
public record SubmitReportRequest(
        @NotNull UUID tenantId,
        @NotNull UUID consumerId,
        @NotNull UUID definitionId,
        @NotBlank @Size(max = 128) String correlationId,
        @NotNull OutputFormat outputFormat,
        String channelOverride,
        @Min(1) Integer version
) {}
