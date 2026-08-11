package com.reportplatform.core.template.application.command;

import com.reportplatform.core.template.domain.model.TemplateComplexity;
import java.util.UUID;

/**
 * US-009. complexity + subReportCount thủ công. force=true để xác nhận publish khi
 * version chưa test render và policy KHÔNG bắt buộc (US-009 S2).
 */
public record PublishTemplateVersionCommand(
        UUID templateId,
        UUID versionId,
        TemplateComplexity complexity,
        int subReportCount,
        boolean force
) {
    public PublishTemplateVersionCommand {
        if (subReportCount < 0) throw new IllegalArgumentException("subReportCount must be >= 0");
    }
}
