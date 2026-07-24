package com.reportplatform.core.job.application.port.out;

import java.time.Duration;
import java.time.Instant;

/**
 * Sinh presigned download URL (S3) có thời hạn.
 */
public interface DownloadUrlPort {
    PresignedUrl presign(String storageKey, Duration ttl);
    record PresignedUrl(String url, Instant expiresAt) {}
}
