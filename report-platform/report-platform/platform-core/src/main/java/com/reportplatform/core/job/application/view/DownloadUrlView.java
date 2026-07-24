package com.reportplatform.core.job.application.view;

import java.time.Instant;
import java.util.UUID;

public record DownloadUrlView(
        UUID jobId,
        String url,
        String contentType,
        long sizeBytes,
        Instant urlExpiresAt
) {}
