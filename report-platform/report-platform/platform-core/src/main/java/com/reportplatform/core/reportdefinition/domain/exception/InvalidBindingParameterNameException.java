package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-010 S6: jrxmlParamName chứa ký tự không hợp lệ (không phải định danh hợp lệ). */
public class InvalidBindingParameterNameException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_INVALID_PARAM_NAME";
    public InvalidBindingParameterNameException(String paramName) {
        super("Tên field không hợp lệ: '" + paramName
                + "'. Chỉ cho phép chữ cái, số, gạch dưới; bắt đầu bằng chữ cái hoặc '_'.");
    }
    @Override public String errorCode() { return CODE; }
}
