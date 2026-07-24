package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateCode;

public class DuplicateTemplateCodeException extends RuntimeException implements ConflictException {
    private static final String CODE = "TEMPLATE_CODE_DUPLICATED";
    public DuplicateTemplateCodeException(TenantId t, TemplateCode c) {
        super("Template code already exists for tenant " + t + ": " + c);
    }
    @Override public String errorCode() { return CODE; }
}
