package com.reportplatform.core.job.infrastructure.render;

import com.reportplatform.core.job.application.port.out.RenderEnginePort;
import com.reportplatform.core.job.domain.model.OutputFormat;
import com.reportplatform.core.platform.jasper.JasperCompileService;
import com.reportplatform.core.platform.jasper.JasperExportService;
import com.reportplatform.core.platform.jasper.JasperFillService;

import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;

import java.util.Objects;
import java.util.UUID;

/**
 * Impl {@link RenderEnginePort} bằng platform/jasper.
 *
 * <p>Adapter chịu trách nhiệm khớp signature THẬT của platform service — KHÔNG sờ application/domain:
 * <pre>
 *   JasperCompileService: JasperReport compile(String fileStorageKey);
 *   JasperFillService:     JasperPrint fill(Object compiled, Object payload);
 *   JasperExportService:   byte[]      export(Object filled, String format);
 * </pre>
 */
public final class JasperRenderEngineAdapter implements RenderEnginePort {

    private final JasperCompileService compileService;
    private final JasperFillService fillService;
    private final JasperExportService exportService;

    public JasperRenderEngineAdapter(JasperCompileService compileService,
                                     JasperFillService fillService,
                                     JasperExportService exportService) {
        this.compileService = Objects.requireNonNull(compileService);
        this.fillService = Objects.requireNonNull(fillService);
        this.exportService = Objects.requireNonNull(exportService);
    }

    @Override
    public RenderedReport render(UUID templateId, String templateChecksum,
                                 String payloadJson, OutputFormat outputFormat) {
        // templateId → storage key của JRXML. Chỉnh quy ước đặt tên key nếu khác.
        String storageKey = templateId.toString() + ".jrxml";

        JasperReport compiled = compileService.compile(storageKey);
        JasperPrint filled = fillService.fill(compiled, payloadJson);
        byte[] content = exportService.export(filled, outputFormat.name());

        return new RenderedReport(content, contentTypeFor(outputFormat));
    }

    private static String contentTypeFor(OutputFormat format) {
        return switch (format) {
            case PDF -> "application/pdf";
            case HTML -> "text/html";
            default -> "application/octet-stream";
        };
    }
}
