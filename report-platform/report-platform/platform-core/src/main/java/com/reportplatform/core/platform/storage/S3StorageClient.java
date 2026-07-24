package com.reportplatform.core.platform.storage;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;

/** Cổng lưu trữ S3 ở tầng platform. Bọc StorageService cũ, giữ nguyên hành vi. */
@Component
public class S3StorageClient {
    private final StorageService storage;
    public S3StorageClient(StorageService storage) { this.storage = Objects.requireNonNull(storage); }
    public void putObject(String key, byte[] content) { storage.upload(content, key); }
    public byte[] getObject(String key) { return storage.download(key); }
    public void deleteObject(String key) { storage.delete(key); }
    public String presignGetUrl(String key, Duration ttl) {
        return storage.generatePresignedUrl(key, (int) Math.max(1, ttl.toMinutes()));
    }
}
