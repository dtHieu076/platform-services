package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class InvalidVersionStatusTransitionException extends RuntimeException implements ConflictException {
    private static final String CODE = "VERSION_STATUS_TRANSITION_INVALID";
    public InvalidVersionStatusTransitionException(ReportDefinitionVersionId v, VersionStatus from, VersionStatus to) {
        super("Invalid version status transition for " + v + ": " + from + " -> " + to);
    }
    @Override public String errorCode() { return CODE; }
}
