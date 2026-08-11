package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import java.util.List;

/** US-042 S2: thiếu param BẮT BUỘC mà template yêu cầu. */
public class MissingRequiredParameterException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_MISSING_REQUIRED_PARAM";
    public MissingRequiredParameterException(List<String> missing) {
        super("Thiếu param bắt buộc mà template yêu cầu: " + missing);
    }
    @Override public String errorCode() { return CODE; }
}
