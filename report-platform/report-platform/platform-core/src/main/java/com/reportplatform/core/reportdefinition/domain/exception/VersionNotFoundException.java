package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;

public class VersionNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "REPORT_DEFINITION_VERSION_NOT_FOUND";
    public VersionNotFoundException(ReportDefinitionId d, ReportDefinitionVersionId v) {
        super("Version " + v + " not found in definition " + d);
    }
    @Override public String errorCode() { return CODE; }
}
