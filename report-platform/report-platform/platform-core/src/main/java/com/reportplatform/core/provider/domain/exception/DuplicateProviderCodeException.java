package com.reportplatform.core.provider.domain.exception;

import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class DuplicateProviderCodeException extends RuntimeException implements ConflictException {
    private static final String CODE = "PROVIDER_CODE_DUPLICATED";
    public DuplicateProviderCodeException(TenantId t, ProviderCode c) {
        super("Provider code already exists for tenant " + t + ": " + c);
    }
    @Override public String errorCode() { return CODE; }
}
