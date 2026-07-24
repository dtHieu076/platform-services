package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class SelfShareNotAllowedException extends RuntimeException implements ValidationException {
    private static final String CODE = "SHARE_PERMISSION_SELF_SHARE";
    public SelfShareNotAllowedException(TenantId tenantId) {
        super("Cannot share to self: " + tenantId);
    }
    @Override public String errorCode() { return CODE; }
}
