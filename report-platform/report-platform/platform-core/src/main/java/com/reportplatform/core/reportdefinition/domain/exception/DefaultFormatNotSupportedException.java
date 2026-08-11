package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-011 S6: defaultFormat không nằm trong supportedFormats. */
public class DefaultFormatNotSupportedException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_DEFAULT_FORMAT_NOT_SUPPORTED";
    public DefaultFormatNotSupportedException(String defaultFormat, String supported) {
        super("defaultFormat " + defaultFormat + " phải nằm trong supportedFormats " + supported);
    }
    @Override public String errorCode() { return CODE; }
}
