package com.reportplatform.core.template.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateStatus;

public class InvalidTemplateStatusTransitionException extends RuntimeException implements ConflictException {
    private static final String CODE = "TEMPLATE_INVALID_STATUS_TRANSITION";
    public InvalidTemplateStatusTransitionException(TemplateId id, TemplateStatus from, TemplateStatus to) {
        super("Invalid template status transition for " + id + ": " + from + " -> " + to);
    }
    @Override public String errorCode() { return CODE; }
}
