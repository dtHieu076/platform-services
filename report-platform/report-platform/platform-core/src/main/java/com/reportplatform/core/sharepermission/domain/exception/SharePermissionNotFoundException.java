package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

public class SharePermissionNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "SHARE_PERMISSION_NOT_FOUND";
    public SharePermissionNotFoundException(SharePermissionId id) {
        super("SharePermission not found: " + id);
    }
    @Override public String errorCode() { return CODE; }
}
