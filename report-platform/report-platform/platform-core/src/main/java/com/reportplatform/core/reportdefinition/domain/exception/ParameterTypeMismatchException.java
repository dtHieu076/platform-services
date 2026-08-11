package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-042 S4: sai kiểu dữ liệu giữa schema (declaredType) và param template. */
public class ParameterTypeMismatchException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_PARAM_TYPE_MISMATCH";
    public ParameterTypeMismatchException(String paramName, String templateType, String schemaType) {
        super("Sai kiểu dữ liệu param: " + paramName
                + " (template=" + templateType + ", schema=" + schemaType + ")");
    }
    @Override public String errorCode() { return CODE; }
}
