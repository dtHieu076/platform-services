package com.reportplatform.core.sharepermission.domain.model;

/**
 * ACTIVE/REVOKED được PERSIST. EXPIRED là trạng thái HIỆU LỰC (effective) tính LAZY
 * ở read-side khi expires_at <= now() — KHÔNG bao giờ được aggregate ghi xuống DB.
 */
public enum PermissionStatus {
    ACTIVE,
    REVOKED,
    EXPIRED;

    public boolean isActive() { return this == ACTIVE; }
}
