package com.reportplatform.core.job.interfaces.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record DownloadUrlResponse(
        UUID jobId, String url, String contentType, long sizeBytes, Instant urlExpiresAt
) {}
