package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/**
 * US-009 S7: file gốc .jrxml của version không khả dụng (mất trên storage) hoặc
 * checksum không khớp (hỏng). Chặn publish, không đổi trạng thái.
 */
public class TemplateIntegrityException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_FILE_INTEGRITY";
    public TemplateIntegrityException(String detail) {
        super("File template không khả dụng hoặc không toàn vẹn: " + detail);
    }
    @Override public String errorCode() { return CODE; }
}
