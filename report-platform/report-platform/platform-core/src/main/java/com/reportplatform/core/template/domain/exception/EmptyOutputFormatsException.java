package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class EmptyOutputFormatsException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_EMPTY_OUTPUT_FORMATS";
    public EmptyOutputFormatsException() { super("outputFormats must contain at least 1 format"); }
    @Override public String errorCode() { return CODE; }
}
