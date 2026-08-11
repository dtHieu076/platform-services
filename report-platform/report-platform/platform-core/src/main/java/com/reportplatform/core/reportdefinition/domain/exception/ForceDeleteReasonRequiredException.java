package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;

/** US-012 S8: cưỡng chế xóa (force=true) BẮT BUỘC kèm reason để ghi audit. */
public class ForceDeleteReasonRequiredException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_FORCE_DELETE_REASON_REQUIRED";
    public ForceDeleteReasonRequiredException() {
        super("Cưỡng chế xóa version (force=true) bắt buộc kèm lý do (reason).");
    }
    @Override public String errorCode() { return CODE; }
}
