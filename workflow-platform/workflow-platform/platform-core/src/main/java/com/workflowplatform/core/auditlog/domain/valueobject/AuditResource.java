package com.workflowplatform.core.auditlog.domain.valueobject;

import java.util.Locale;
import java.util.Objects;

/**
 * Value Object lưu trữ thông tin về tài nguyên bị tác động.
 */
public record AuditResource(
        String resourceType,
        String resourceId,
        String resourceName) {

    public AuditResource {
        Objects.requireNonNull(resourceType, "resourceType must not be null");
        Objects.requireNonNull(resourceId, "resourceId must not be null");
        resourceType = resourceType.trim().toLowerCase(Locale.ROOT);
        resourceId = resourceId.trim();
        resourceName = resourceName == null ? null : resourceName.trim();

        if (resourceType.isBlank()) {
            throw new IllegalArgumentException("RESOURCE_TYPE_REQUIRED");
        }
        if (resourceId.isBlank()) {
            throw new IllegalArgumentException("RESOURCE_ID_REQUIRED");
        }
    }

    public static AuditResource of(String resourceType, String resourceId, String resourceName) {
        return new AuditResource(resourceType, resourceId, resourceName);
    }
}