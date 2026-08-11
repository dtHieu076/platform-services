package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.NotFoundException;

/** US-012 S3: deprecate một field không tồn tại trong schema của version. */
public class BindingNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "DEFINITION_BINDING_NOT_FOUND";
    public BindingNotFoundException(String field) {
        super("Field không tồn tại trong schema: " + field);
    }
    @Override public String errorCode() { return CODE; }
}
