package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-042 S4: binding phải khai declaredType để cross-check kiểu (bắt buộc). */
public class MissingDeclaredTypeException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_MISSING_DECLARED_TYPE";
    public MissingDeclaredTypeException(String paramName) {
        super("Field '" + paramName + "' phải khai declaredType (kiểu dữ liệu) để đối chiếu với template.");
    }
    @Override public String errorCode() { return CODE; }
}
