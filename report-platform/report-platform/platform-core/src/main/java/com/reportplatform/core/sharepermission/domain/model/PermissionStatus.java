package com.reportplatform.core.sharepermission.domain.model;

public enum PermissionStatus {
    ACTIVE,
    REVOKED;

    public boolean isActive() { return this == ACTIVE; }
}
