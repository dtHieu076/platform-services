package com.reportplatform.core.template.interfaces.rest.dto.request;

import com.reportplatform.core.template.domain.model.OutputFormat;
import jakarta.validation.constraints.NotNull;

/** US-008: body test render. sampleDataJson nullable; outputFormat bắt buộc. */
public record TestRenderRequest(String sampleDataJson, @NotNull OutputFormat outputFormat) {}
