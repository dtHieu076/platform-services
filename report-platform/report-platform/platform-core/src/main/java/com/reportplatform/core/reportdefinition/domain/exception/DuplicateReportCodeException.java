package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.ReportCode;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class DuplicateReportCodeException extends RuntimeException implements ConflictException {
    private static final String CODE = "REPORT_CODE_DUPLICATED";
    public DuplicateReportCodeException(TenantId t, ReportCode c) {
        super("ReportCode already exists for tenant " + t + ": " + c);
    }
    @Override public String errorCode() { return CODE; }
}
