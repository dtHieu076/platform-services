package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class InvalidJrxmlException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_INVALID_JRXML";
    public InvalidJrxmlException(String detail) { super("Invalid JRXML: " + detail); }
    public InvalidJrxmlException(String detail, Throwable cause) { super("Invalid JRXML: " + detail, cause); }
    @Override public String errorCode() { return CODE; }
}
