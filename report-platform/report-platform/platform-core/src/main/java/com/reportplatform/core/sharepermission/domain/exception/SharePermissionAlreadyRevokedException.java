package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

public class SharePermissionAlreadyRevokedException extends RuntimeException implements ConflictException {
    private static final String CODE = "SHARE_PERMISSION_ALREADY_REVOKED";
    public SharePermissionAlreadyRevokedException(SharePermissionId id) {
        super("SharePermission already revoked: " + id);
    }
    @Override public String errorCode() { return CODE; }
}
