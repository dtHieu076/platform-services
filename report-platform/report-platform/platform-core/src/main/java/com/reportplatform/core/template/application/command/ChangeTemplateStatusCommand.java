package com.reportplatform.core.template.application.command;

import com.reportplatform.core.template.domain.model.TemplateStatus;
import java.util.UUID;

/** US-047: đổi status template (ACTIVE/INACTIVE/ARCHIVED). */
public record ChangeTemplateStatusCommand(UUID templateId, TemplateStatus newStatus) {
    public ChangeTemplateStatusCommand {
        if (newStatus == null) throw new IllegalArgumentException("newStatus must not be null");
    }
}
