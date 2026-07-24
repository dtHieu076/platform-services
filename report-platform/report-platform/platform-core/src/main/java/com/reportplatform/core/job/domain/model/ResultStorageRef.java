package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * Tham chiếu tới file output đã render, lưu trên storage.
 *
 * @param storageKey key trên S3/MinIO
 * @param sizeBytes  kích thước file
 * @param contentType MIME type (VD application/pdf)
 * @param checksum   SHA-256 của file output (verify khi download)
 */
public record ResultStorageRef(
        String storageKey,
        long sizeBytes,
        String contentType,
        String checksum
) implements ValueObject {
    public ResultStorageRef {
        Objects.requireNonNull(storageKey, "storageKey");
        Objects.requireNonNull(contentType, "contentType");
        Objects.requireNonNull(checksum, "checksum");
        if (sizeBytes <= 0) throw new IllegalArgumentException("sizeBytes > 0");
    }
}
