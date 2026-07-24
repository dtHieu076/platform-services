package com.reportplatform.core.sharepermission.domain.exception;

import com.reportplatform.core.shared.domain.exception.ForbiddenException;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.UUID;

public class DefinitionNotOwnedException extends RuntimeException implements ForbiddenException {
    private static final String CODE = "SHARE_PERMISSION_DEFINITION_NOT_OWNED";
    public DefinitionNotOwnedException(TenantId owner, UUID definitionId) {
        super("Tenant " + owner + " does not own definition " + definitionId);
    }
    @Override public String errorCode() { return CODE; }
}
