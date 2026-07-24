package com.reportplatform.core.provider.domain.exception;

import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class ProviderNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "PROVIDER_NOT_FOUND";
    public ProviderNotFoundException(ProviderId id) { super("Provider not found: " + id); }
    public ProviderNotFoundException(TenantId t, ProviderCode c) {
        super("Provider not found for tenant " + t + " code " + c);
    }
    @Override public String errorCode() { return CODE; }
}
