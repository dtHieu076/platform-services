package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class SampleDataTooLargeException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_SAMPLE_DATA_TOO_LARGE";
    public SampleDataTooLargeException(long actualBytes, long maxBytes) {
        super("Data mẫu vượt kích thước tối đa (" + (maxBytes / (1024 * 1024)) + " MB). Thực tế: "
                + actualBytes + " bytes.");
    }
    @Override public String errorCode() { return CODE; }
}
