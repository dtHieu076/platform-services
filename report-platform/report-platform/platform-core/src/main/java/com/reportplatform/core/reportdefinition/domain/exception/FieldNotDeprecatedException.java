package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;

/** US-012: không được xóa field chưa deprecate — phải deprecate trước rồi mới ẩn. */
public class FieldNotDeprecatedException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_FIELD_NOT_DEPRECATED";
    public FieldNotDeprecatedException(String field) {
        super("Field '" + field + "' phải được đánh dấu deprecated trước khi loại bỏ.");
    }
    @Override public String errorCode() { return CODE; }
}
