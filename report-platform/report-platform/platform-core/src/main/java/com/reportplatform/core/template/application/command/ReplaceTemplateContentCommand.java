package com.reportplatform.core.template.application.command;

import java.util.UUID;

public record ReplaceTemplateContentCommand(UUID templateId, byte[] jrxmlContent) {
    public ReplaceTemplateContentCommand {
        if (jrxmlContent == null || jrxmlContent.length == 0) {
            throw new IllegalArgumentException("jrxmlContent must not be empty");
        }
    }
}
