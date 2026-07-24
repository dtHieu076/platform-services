package com.reportplatform.core.provider.domain.exception;

import com.reportplatform.core.shared.domain.exception.UnauthorizedException;

public class InvalidProviderApiKeyException extends RuntimeException implements UnauthorizedException {
    private static final String CODE = "PROVIDER_INVALID_API_KEY";
    public InvalidProviderApiKeyException() { super("Invalid or inactive provider API key"); }
    @Override public String errorCode() { return CODE; }
}
