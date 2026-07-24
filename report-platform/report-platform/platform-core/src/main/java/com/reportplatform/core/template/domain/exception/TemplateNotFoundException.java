package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.domain.model.TemplateCode;
import com.reportplatform.core.template.domain.model.TemplateId;

public class TemplateNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "TEMPLATE_NOT_FOUND";
    public TemplateNotFoundException(TemplateId id) { super("Template not found: " + id); }
    public TemplateNotFoundException(TenantId t, TemplateCode c) {
        super("Template not found for tenant " + t + " code " + c);
    }
    @Override public String errorCode() { return CODE; }
}
