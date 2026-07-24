package com.reportplatform.core.provider.domain.exception;

import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class ProviderAlreadyInactiveException extends RuntimeException implements ConflictException {
    private static final String CODE = "PROVIDER_ALREADY_INACTIVE";
    public ProviderAlreadyInactiveException(ProviderId id) { super("Provider already inactive: " + id); }
    @Override public String errorCode() { return CODE; }
}
