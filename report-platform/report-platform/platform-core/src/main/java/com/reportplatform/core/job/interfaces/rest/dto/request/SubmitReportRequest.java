package com.reportplatform.core.job.interfaces.rest.dto.request;

import com.reportplatform.core.job.domain.model.OutputFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Consumer submit report. tenantId + consumerId thường lấy từ SecurityContext
 * (ApiKeyAuthFilter). Ở đây expose ra body cho MVP; có thể siết sau.
 * channelOverride nullable: "SYNC"/"ASYNC"/null.
 */
public record SubmitReportRequest(
        @NotNull UUID tenantId,
        @NotNull UUID consumerId,
        @NotNull UUID definitionId,
        @NotBlank @Size(max = 128) String correlationId,
        @NotNull OutputFormat outputFormat,
        String channelOverride
) {}
