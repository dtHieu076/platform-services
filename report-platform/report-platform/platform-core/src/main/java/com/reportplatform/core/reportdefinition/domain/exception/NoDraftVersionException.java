package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class NoDraftVersionException extends RuntimeException implements ConflictException {
    private static final String CODE = "NO_DRAFT_VERSION";
    public NoDraftVersionException(ReportDefinitionId d) {
        super("No DRAFT version to operate on in definition " + d);
    }
    @Override public String errorCode() { return CODE; }
}
