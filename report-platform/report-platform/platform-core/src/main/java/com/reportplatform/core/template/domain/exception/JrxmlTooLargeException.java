package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class JrxmlTooLargeException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_JRXML_TOO_LARGE";
    public JrxmlTooLargeException(long actualBytes, long maxBytes) {
        super("File vượt quá kích thước tối đa cho phép ("
                + (maxBytes / (1024 * 1024)) + " MB). Kích thước thực: " + actualBytes + " bytes.");
    }
    @Override public String errorCode() { return CODE; }
}
