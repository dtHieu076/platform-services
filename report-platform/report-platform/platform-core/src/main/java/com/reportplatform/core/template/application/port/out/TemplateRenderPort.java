package com.reportplatform.core.template.application.port.out;

import com.reportplatform.core.template.domain.model.OutputFormat;

/**
 * Port render dùng cho TEST RENDER (US-008). Adapter ẩn JasperReports (platform/jasper):
 * compile(storageKey) -> fill(sampleDataJson) -> export(format).
 * Ném RuntimeException nếu compile/fill lỗi (use case bắt và map TestRenderFailedException).
 */
public interface TemplateRenderPort {
    Rendered render(String storageKey, String sampleDataJson, OutputFormat outputFormat);
    record Rendered(byte[] content, String contentType) {}
}
