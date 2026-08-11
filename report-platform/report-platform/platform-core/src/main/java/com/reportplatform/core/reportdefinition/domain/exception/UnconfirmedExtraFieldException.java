package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import java.util.List;

/**
 * US-042 S3 (soft mode): schema có field KHÔNG được template sử dụng. Cảnh báo và
 * yêu cầu Admin xác nhận (confirmExtraFields=true) mới cho publish. Map -> 409.
 */
public class UnconfirmedExtraFieldException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_UNCONFIRMED_EXTRA_FIELD";
    public UnconfirmedExtraFieldException(List<String> extraFields) {
        super("Field không được template sử dụng: " + extraFields
                + ". Gửi lại confirmExtraFields=true để xác nhận publish (field data-only).");
    }
    @Override public String errorCode() { return CODE; }
}
