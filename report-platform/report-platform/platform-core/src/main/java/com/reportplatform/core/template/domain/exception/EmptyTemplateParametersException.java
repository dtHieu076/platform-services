package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

public class EmptyTemplateParametersException extends RuntimeException implements ValidationException {
    private static final String CODE = "TEMPLATE_EMPTY_PARAMETERS";
    public EmptyTemplateParametersException() {
        super("Template must have at least 1 JRXML parameter");
    }
    @Override public String errorCode() { return CODE; }
}
