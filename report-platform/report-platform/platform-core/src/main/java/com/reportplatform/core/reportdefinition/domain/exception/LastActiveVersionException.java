package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;

/** US-012 S7: không cho archive version PUBLISHED cuối cùng (phải luôn còn ≥1 bản dùng được). */
public class LastActiveVersionException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_LAST_ACTIVE_VERSION";
    public LastActiveVersionException(ReportDefinitionId id) {
        super("Không thể lưu trữ version PUBLISHED cuối cùng của definition " + id
                + ". Phải luôn có ít nhất 1 version PUBLISHED; muốn tắt hẳn hãy INACTIVE cả Definition.");
    }
    @Override public String errorCode() { return CODE; }
}
