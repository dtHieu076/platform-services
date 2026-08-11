package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.template.domain.model.TemplateVersionId;

/**
 * US-009 S2: version chưa test render (policy không bắt buộc). Chặn mềm để cảnh báo;
 * client gửi lại force=true để xác nhận publish. Map -> 409.
 */
public class TemplateNotTestRenderedException extends RuntimeException implements ConflictException {
    private static final String CODE = "TEMPLATE_NOT_TEST_RENDERED";
    public TemplateNotTestRenderedException(TemplateVersionId versionId) {
        super("Version " + versionId + " chưa test render. Khuyến nghị test trước; "
                + "gửi lại force=true nếu vẫn muốn publish.");
    }
    @Override public String errorCode() { return CODE; }
}
