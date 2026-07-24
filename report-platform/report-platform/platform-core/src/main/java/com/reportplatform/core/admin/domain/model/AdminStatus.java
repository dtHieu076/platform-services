package com.reportplatform.core.admin.domain.model;

public enum AdminStatus {
    ACTIVE,
    LOCKED,       // đăng nhập sai quá số lần cho phép
    DISABLED;     // do super admin vô hiệu hóa

    public boolean canLogin() {
        return this == ACTIVE;
    }
}
