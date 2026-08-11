package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-011 S7: supportedFormats rỗng. */
public class EmptySupportedFormatsException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_EMPTY_SUPPORTED_FORMATS";
    public EmptySupportedFormatsException() { super("Phải hỗ trợ ít nhất một output format."); }
    @Override public String errorCode() { return CODE; }
}
