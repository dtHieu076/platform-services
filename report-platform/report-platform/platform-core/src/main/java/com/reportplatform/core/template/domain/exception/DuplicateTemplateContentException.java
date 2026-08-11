package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/**
 * US-007 S8: nội dung upload trùng checksum version hiện tại. Ném để cảnh báo;
 * client có thể gửi lại với force=true để vẫn tạo version mới (tránh version rác).
 */
public class DuplicateTemplateContentException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_DUPLICATE_CONTENT";
    public DuplicateTemplateContentException(String checksum) {
        super("Nội dung trùng version hiện tại (checksum=" + checksum
                + "). Gửi lại với force=true nếu vẫn muốn tạo version mới.");
    }
    @Override public String errorCode() { return CODE; }
}
