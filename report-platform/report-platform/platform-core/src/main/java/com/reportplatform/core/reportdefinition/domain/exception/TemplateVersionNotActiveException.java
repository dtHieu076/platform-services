package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import java.util.UUID;

/**
 * US-010 S7: không cho PUBLISH Definition khi template tham chiếu chưa có version
 * PUBLISHED (ACTIVE). Map -> 409.
 */
public class TemplateVersionNotActiveException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_TEMPLATE_VERSION_NOT_ACTIVE";
    public TemplateVersionNotActiveException(UUID templateId, String actualStatus) {
        super("Không thể publish Definition: template " + templateId
                + " chưa có version ACTIVE (trạng thái hiện tại: " + actualStatus + ").");
    }
    @Override public String errorCode() { return CODE; }
}
