package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class TestRenderTimeoutException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_TEST_RENDER_TIMEOUT";
    public TestRenderTimeoutException(long timeoutSeconds) {
        super("Test render quá thời gian (" + timeoutSeconds + "s), kiểm tra lại template/data.");
    }
    @Override public String errorCode() { return CODE; }
}
