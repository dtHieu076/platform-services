package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class ReportDefinitionNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "REPORT_DEFINITION_NOT_FOUND";
    public ReportDefinitionNotFoundException(ReportDefinitionId id) {
        super("ReportDefinition not found: " + id);
    }
    public ReportDefinitionNotFoundException(TenantId t, ReportCode c) {
        super("ReportDefinition not found for tenant " + t + " code " + c);
    }
    @Override public String errorCode() { return CODE; }
}
