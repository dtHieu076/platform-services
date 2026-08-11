package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/**
 * US-008 S2 (compile lỗi) / S3 (thiếu field data). Mang chi tiết lỗi từ engine
 * để Admin sửa template/data. Map -> 400.
 */
public class TestRenderFailedException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_TEST_RENDER_FAILED";
    public TestRenderFailedException(String detail) { super("Test render thất bại: " + detail); }
    @Override public String errorCode() { return CODE; }
}
