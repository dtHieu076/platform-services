package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-010 S6: hai binding cùng jrxmlParamName. */
public class DuplicateBindingParameterException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_DUPLICATE_BINDING";
    public DuplicateBindingParameterException(String paramName) {
        super("Tên field bị trùng trong schema: " + paramName);
    }
    @Override public String errorCode() { return CODE; }
}
