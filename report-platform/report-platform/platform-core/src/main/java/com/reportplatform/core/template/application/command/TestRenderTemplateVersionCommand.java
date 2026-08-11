package com.reportplatform.core.template.application.command;

import com.reportplatform.core.template.domain.model.OutputFormat;
import java.util.UUID;

/** US-008. sampleDataJson nullable (dùng JREmptyDataSource nếu null). */
public record TestRenderTemplateVersionCommand(
        UUID templateId,
        UUID versionId,
        String sampleDataJson,
        OutputFormat outputFormat
) {
    public TestRenderTemplateVersionCommand {
        if (outputFormat == null) throw new IllegalArgumentException("outputFormat must not be null");
    }
}
