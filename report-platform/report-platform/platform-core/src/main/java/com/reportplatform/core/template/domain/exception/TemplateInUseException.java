package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.template.domain.model.TemplateId;

/**
 * US-047 S3/S5: không xoá cứng được template đang còn phụ thuộc (Definition tham chiếu
 * hoặc lịch sử job). Gợi ý chuyển INACTIVE/ARCHIVED thay vì xoá.
 */
public class TemplateInUseException extends RuntimeException implements ConflictException {
    private static final String CODE = "TEMPLATE_IN_USE";
    public TemplateInUseException(TemplateId id, String dependencyDetail) {
        super("Không thể xoá cứng template " + id + " vì còn phụ thuộc [" + dependencyDetail
                + "]. Hãy chuyển INACTIVE hoặc ARCHIVED thay vì xoá.");
    }
    @Override public String errorCode() { return CODE; }
}
