package com.reportplatform.core.template.interfaces.rest.dto.request;

import com.reportplatform.core.template.domain.model.TemplateComplexity;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * US-009 body publish. force=true xác nhận publish khi chưa test render (S2);
 * mặc định false.
 */
public record PublishTemplateVersionRequest(
        @NotNull TemplateComplexity complexity,
        @Min(0) int subReportCount,
        boolean force
) {}
