package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.UUID;

public class DuplicateSharePermissionException extends RuntimeException implements ConflictException {
    private static final String CODE = "SHARE_PERMISSION_DUPLICATED";
    public DuplicateSharePermissionException(TenantId grantee, UUID definitionId) {
        super("Active share permission already exists for grantee " + grantee
                + " on definition " + definitionId);
    }
    @Override public String errorCode() { return CODE; }
}
