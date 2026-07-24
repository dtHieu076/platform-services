package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

import java.util.List;

public class UnknownJrxmlParameterException extends RuntimeException implements ValidationException {
    private static final String CODE = "BINDING_UNKNOWN_PARAM";
    public UnknownJrxmlParameterException(String paramName, List<String> known) {
        super("Parameter '" + paramName + "' does not exist in JRXML. Known: " + known);
    }
    @Override public String errorCode() { return CODE; }
}
