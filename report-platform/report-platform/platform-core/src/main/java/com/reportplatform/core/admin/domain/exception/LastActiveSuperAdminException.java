package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.shared.domain.exception.ConflictException;

/** Không được vô hiệu hóa SUPER_ADMIN đang ACTIVE cuối cùng (chống self-lockout hệ thống). */
public class LastActiveSuperAdminException extends RuntimeException implements ConflictException {
    private static final String CODE = "ADMIN_LAST_ACTIVE_SUPER_ADMIN";
    public LastActiveSuperAdminException(AdminId id) {
        super("Không thể vô hiệu hóa SUPER_ADMIN đang hoạt động cuối cùng: " + id);
    }
    @Override public String errorCode() { return CODE; }
}
