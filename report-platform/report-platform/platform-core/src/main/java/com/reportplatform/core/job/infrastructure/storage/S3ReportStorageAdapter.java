package com.reportplatform.core.job.infrastructure.storage;

import com.reportplatform.core.job.application.port.out.ReportStoragePort;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.platform.storage.S3StorageClient;

import java.util.Objects;

/**
 * Impl {@link ReportStoragePort} bằng platform/storage/S3StorageClient.
 * Key convention: {@code results/{jobId}/report.{ext}}. Ở đây dùng generic "output".
 */
public final class S3ReportStorageAdapter implements ReportStoragePort {

    private static final String KEY_TEMPLATE = "results/%s/output";

    private final S3StorageClient client;

    public S3ReportStorageAdapter(S3StorageClient client) {
        this.client = Objects.requireNonNull(client);
    }

    @Override
    public String upload(JobId jobId, byte[] content, String contentType) {
        String key = String.format(KEY_TEMPLATE, jobId.value());
        client.putObject(key, content);
        return key;
    }
}
