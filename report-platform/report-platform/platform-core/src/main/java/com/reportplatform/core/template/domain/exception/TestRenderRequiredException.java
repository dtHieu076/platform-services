package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.template.domain.model.TemplateVersionId;

/** US-009 S6: môi trường bắt buộc test render trước publish. Map -> 409. */
public class TestRenderRequiredException extends RuntimeException implements ConflictException {
    private static final String CODE = "TEMPLATE_TEST_RENDER_REQUIRED";
    public TestRenderRequiredException(TemplateVersionId versionId) {
        super("Bắt buộc test render trước khi publish version " + versionId + ".");
    }
    @Override public String errorCode() { return CODE; }
}
