package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import java.util.List;

/** US-010 S6: declaredType không thuộc danh sách kiểu cho phép. */
public class InvalidDeclaredTypeException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_INVALID_DECLARED_TYPE";
    public InvalidDeclaredTypeException(String paramName, String declaredType, List<String> allowed) {
        super("Kiểu dữ liệu không hợp lệ cho field '" + paramName + "': '" + declaredType
                + "'. Cho phép: " + allowed);
    }
    @Override public String errorCode() { return CODE; }
}
