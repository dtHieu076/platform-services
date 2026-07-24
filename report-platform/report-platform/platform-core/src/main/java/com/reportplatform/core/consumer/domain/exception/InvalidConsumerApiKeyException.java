package com.reportplatform.core.consumer.domain.exception;

import com.reportplatform.core.shared.domain.exception.UnauthorizedException;

public class InvalidConsumerApiKeyException extends RuntimeException implements UnauthorizedException {
    private static final String CODE = "CONSUMER_INVALID_API_KEY";
    public InvalidConsumerApiKeyException() { super("Invalid or inactive consumer API key"); }
    @Override public String errorCode() { return CODE; }
}
