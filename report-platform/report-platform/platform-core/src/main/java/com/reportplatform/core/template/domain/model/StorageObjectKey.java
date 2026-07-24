package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * Khóa của object trên S3/MinIO — VD: "tenants/{tenantId}/templates/{templateId}/report.jrxml".
 * Không chứa bucket name (bucket lấy từ TenantConfig hoặc default).
 */
public record StorageObjectKey(String value) implements ValueObject {
    public StorageObjectKey {
        Objects.requireNonNull(value, "StorageObjectKey value must not be null");
        String v = value.trim();
        if (v.isEmpty() || v.length() > 1024) {
            throw new IllegalArgumentException("StorageObjectKey length 1..1024");
        }
        if (v.startsWith("/") || v.contains("..")) {
            throw new IllegalArgumentException("StorageObjectKey must not start with '/' or contain '..'");
        }
    }
    public static StorageObjectKey of(String v) { return new StorageObjectKey(v); }
    @Override public String toString() { return value; }
}
