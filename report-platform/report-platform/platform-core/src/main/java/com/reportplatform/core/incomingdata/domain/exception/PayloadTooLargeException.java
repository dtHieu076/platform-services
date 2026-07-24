package com.reportplatform.core.incomingdata.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class PayloadTooLargeException extends RuntimeException implements ValidationException {
    private static final String CODE = "INCOMING_DATA_PAYLOAD_TOO_LARGE";
    public PayloadTooLargeException(int size, int max) {
        super("Payload size " + size + " exceeds max " + max);
    }
    @Override public String errorCode() { return CODE; }
}
