package com.reportplatform.core.sharepermission.domain.model;

/**
 * Loại quyền được chia sẻ:
 *   VIEW    — chỉ xem definition (không submit report)
 *   EXECUTE — có thể submit report qua definition này
 */
public enum PermissionType {
    VIEW,
    EXECUTE;

    public boolean canExecute() { return this == EXECUTE; }
}
