package com.reportplatform.core.infrastructure.storage;

import org.springframework.stereotype.Service;
import java.io.InputStream;

@Service
public class StorageService {

    public String upload(byte[] bytes, String path) {
        // Mock S3 upload returning key path
        return path;
    }

    public String upload(InputStream inputStream, long size, String path) {
        return path;
    }

    public String uploadTemp(byte[] bytes, String path, int ttlMinutes) {
        return path;
    }

    public String generatePresignedUrl(String storageKey, int expirationMinutes) {
        return "https://storage.mock-provider.internal/" + storageKey + "?expires=" + expirationMinutes;
    }

    public void delete(String storageKey) {
        // No-op mock delete
    }
}
