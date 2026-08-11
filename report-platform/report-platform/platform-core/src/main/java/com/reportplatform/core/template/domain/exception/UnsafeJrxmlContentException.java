package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class UnsafeJrxmlContentException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_UNSAFE_CONTENT";
    public UnsafeJrxmlContentException(String detail) {
        super("Template chứa nội dung không được phép: " + detail);
    }
    @Override public String errorCode() { return CODE; }
}
