package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class VersionNotMutableException extends RuntimeException implements ConflictException {
    private static final String CODE = "VERSION_NOT_MUTABLE";
    public VersionNotMutableException(ReportDefinitionVersionId v, VersionStatus status) {
        super("Version " + v + " is not mutable (status=" + status + ")");
    }
    @Override public String errorCode() { return CODE; }
}
