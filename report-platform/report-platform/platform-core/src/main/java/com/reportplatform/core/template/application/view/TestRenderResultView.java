package com.reportplatform.core.template.application.view;

import com.reportplatform.core.template.domain.model.OutputFormat;

/** Kết quả test render — preview inline, KHÔNG lưu (US-008 S4). */
public record TestRenderResultView(OutputFormat outputFormat, String contentType, byte[] content) {}
