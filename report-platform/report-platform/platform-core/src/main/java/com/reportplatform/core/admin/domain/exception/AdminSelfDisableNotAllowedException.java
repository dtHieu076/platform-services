package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.shared.domain.exception.ConflictException;

/** Admin không được tự vô hiệu hóa chính mình (US-02/BD). */
public class AdminSelfDisableNotAllowedException extends RuntimeException implements ConflictException {
    private static final String CODE = "ADMIN_SELF_DISABLE_NOT_ALLOWED";
    public AdminSelfDisableNotAllowedException(AdminId id) {
        super("Admin không thể tự vô hiệu hóa chính mình: " + id);
    }
    @Override public String errorCode() { return CODE; }
}
