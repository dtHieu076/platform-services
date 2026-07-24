package com.reportplatform.core.tenant.domain.model;

/**
 * Trạng thái vòng đời của Tenant.
 */
public enum TenantStatus {
    ACTIVE,
    SUSPENDED,
    ARCHIVED;

    /**
     * Kiểm tra transition có hợp lệ không (invariant của Aggregate).
     * ACTIVE  → SUSPENDED, ARCHIVED
     * SUSPENDED → ACTIVE, ARCHIVED
     * ARCHIVED → (terminal)
     */
    public boolean canTransitionTo(TenantStatus next) {
        if (this == next) return false;
        return switch (this) {
            case ACTIVE -> next == SUSPENDED || next == ARCHIVED;
            case SUSPENDED -> next == ACTIVE || next == ARCHIVED;
            case ARCHIVED -> false;
        };
    }
}
