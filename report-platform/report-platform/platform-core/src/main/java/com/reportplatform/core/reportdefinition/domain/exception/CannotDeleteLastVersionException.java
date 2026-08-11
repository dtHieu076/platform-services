package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;

/** US-012: Definition phải luôn còn ≥1 version — không cho xóa version cuối cùng. */
public class CannotDeleteLastVersionException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_CANNOT_DELETE_LAST_VERSION";
    public CannotDeleteLastVersionException(ReportDefinitionId id) {
        super("Không thể xóa version cuối cùng của definition " + id
                + " (Definition phải luôn còn ít nhất 1 version).");
    }
    @Override public String errorCode() { return CODE; }
}
