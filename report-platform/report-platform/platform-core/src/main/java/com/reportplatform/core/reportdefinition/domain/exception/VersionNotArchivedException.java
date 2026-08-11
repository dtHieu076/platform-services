package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

/** US-012 S8 / A1: chỉ được xóa cứng version ARCHIVED; PUBLISHED/DRAFT không cho xóa. */
public class VersionNotArchivedException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_VERSION_NOT_ARCHIVED";
    public VersionNotArchivedException(ReportDefinitionVersionId versionId, String currentStatus) {
        super("Chỉ được xóa cứng version đã ARCHIVED. Version " + versionId
                + " đang ở trạng thái " + currentStatus + ".");
    }
    @Override public String errorCode() { return CODE; }
}
