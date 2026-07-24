package com.reportplatform.core.job.infrastructure.storage;

import com.reportplatform.core.job.application.port.out.DownloadUrlPort;
import com.reportplatform.core.platform.storage.S3StorageClient;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Impl {@link DownloadUrlPort} bằng presigned URL của S3.
 *
 * <p>platform.storage.S3StorageClient BẮT BUỘC expose:
 * <pre>String presignGetUrl(String key, Duration ttl);</pre>
 */
public final class S3DownloadUrlAdapter implements DownloadUrlPort {

    private final S3StorageClient client;

    public S3DownloadUrlAdapter(S3StorageClient client) {
        this.client = Objects.requireNonNull(client);
    }

    @Override
    public PresignedUrl presign(String storageKey, Duration ttl) {
        String url = client.presignGetUrl(storageKey, ttl);
        return new PresignedUrl(url, Instant.now().plus(ttl));
    }
}
