package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersionId;

public class TemplateVersionNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "TEMPLATE_VERSION_NOT_FOUND";
    public TemplateVersionNotFoundException(TemplateId templateId, TemplateVersionId versionId) {
        super("Template version not found: template=" + templateId + " version=" + versionId);
    }
    @Override public String errorCode() { return CODE; }
}
