package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;

/** US-012 S5: field mới deprecated chưa đủ 2 version phát hành -> chưa được loại bỏ. */
public class DeprecationWindowNotMetException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_DEPRECATION_WINDOW_NOT_MET";
    public DeprecationWindowNotMetException(String field, int deprecatedSince, int currentVersion) {
        super("Field '" + field + "' deprecated từ version " + deprecatedSince
                + "; phải giữ đủ 2 version phát hành (hiện tại " + currentVersion
                + ", mới " + (currentVersion - deprecatedSince) + " bước).");
    }
    @Override public String errorCode() { return CODE; }
}
