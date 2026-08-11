package com.reportplatform.core.template.infrastructure.render;

import com.reportplatform.core.platform.jasper.JasperCompileService;
import com.reportplatform.core.platform.jasper.JasperExportService;
import com.reportplatform.core.platform.jasper.JasperFillService;
import com.reportplatform.core.template.application.port.out.TemplateRenderPort;
import com.reportplatform.core.template.domain.model.OutputFormat;

import java.util.Objects;

/**
 * Adapter test render — dùng chung engine platform/jasper với luồng chính (nhất quán).
 * KHÔNG upload storage, KHÔNG lưu kết quả (US-008 S4) — chỉ trả bytes.
 */
public final class JasperTemplateRenderAdapter implements TemplateRenderPort {
    private final JasperCompileService compileService;
    private final JasperFillService fillService;
    private final JasperExportService exportService;

    public JasperTemplateRenderAdapter(JasperCompileService compileService,
                                       JasperFillService fillService,
                                       JasperExportService exportService) {
        this.compileService = Objects.requireNonNull(compileService);
        this.fillService = Objects.requireNonNull(fillService);
        this.exportService = Objects.requireNonNull(exportService);
    }

    @Override
    public Rendered render(String storageKey, String sampleDataJson, OutputFormat outputFormat) {
        Object compiled = compileService.compile(storageKey);            // S2: compile lỗi -> ném
        Object filled = fillService.fill(compiled, sampleDataJson);      // S3: thiếu field -> ném
        byte[] content = exportService.export(filled, outputFormat.name());
        return new Rendered(content, contentTypeFor(outputFormat));
    }

    private static String contentTypeFor(OutputFormat format) {
        return switch (format) {
            case PDF -> "application/pdf";
            case HTML -> "text/html";
            case CSV -> "text/csv";
            case XLSX -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case XLS -> "application/vnd.ms-excel";
            case DOCX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        };
    }
}
