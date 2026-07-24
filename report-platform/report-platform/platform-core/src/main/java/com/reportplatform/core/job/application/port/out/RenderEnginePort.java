package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.OutputFormat;

import java.util.UUID;

/**
 * Port ẩn JasperReports engine. Adapter (lượt 9) gọi platform/jasper.
 */
public interface RenderEnginePort {

    /**
     * Render report.
     * @param templateId        id template để load JRXML
     * @param templateChecksum  checksum verify integrity
     * @param payloadJson       data đã claim
     * @param outputFormat      định dạng đích
     * @return kết quả render (bytes + content type)
     */
    RenderedReport render(UUID templateId, String templateChecksum,
                          String payloadJson, OutputFormat outputFormat);

    record RenderedReport(byte[] content, String contentType) {}
}
