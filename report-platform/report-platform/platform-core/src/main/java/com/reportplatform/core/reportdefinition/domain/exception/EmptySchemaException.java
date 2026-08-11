package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-010 S5: schema (bindings) rỗng trong khi template có tham số. */
public class EmptySchemaException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_EMPTY_SCHEMA";
    public EmptySchemaException() {
        super("Schema phải có ít nhất một field vì template có tham số cần ánh xạ.");
    }
    @Override public String errorCode() { return CODE; }
}
