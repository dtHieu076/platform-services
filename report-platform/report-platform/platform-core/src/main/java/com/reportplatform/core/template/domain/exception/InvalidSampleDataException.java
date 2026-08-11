package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class InvalidSampleDataException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_INVALID_SAMPLE_DATA";
    public InvalidSampleDataException(String detail) { super("Data mẫu JSON không hợp lệ: " + detail); }
    @Override public String errorCode() { return CODE; }
}
