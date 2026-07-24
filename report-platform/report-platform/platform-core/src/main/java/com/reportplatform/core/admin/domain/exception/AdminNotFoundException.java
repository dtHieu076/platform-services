package com.reportplatform.core.admin.domain.exception;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.exception.NotFoundException;

public class AdminNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "ADMIN_NOT_FOUND";
    public AdminNotFoundException(AdminId id) { super("Admin not found: " + id); }
    public AdminNotFoundException(Username u)  { super("Admin not found by username: " + u); }
    @Override public String errorCode() { return CODE; }
}
